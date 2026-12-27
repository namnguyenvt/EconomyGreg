package dev.economygreg.economy;

import dev.economygreg.registry.LegacyMode;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import net.minecraft.server.MinecraftServer;

import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class EconomyData extends SavedData {

    private static final String FILE =
            "economygreg_accounts";

    private static final int SCHEMA = 4;

    private final Ledger ledger;

    final Bank bank;

    public final Market market = new Market();

    boolean terminalPlaced;

    boolean migrated;

    private final Map<UUID, ArrayDeque<String>> history =
            new HashMap<>();

    private EconomyData(Ledger ledger) {

        this.ledger = ledger;

        this.bank = new Bank(ledger);
    }

    public static EconomyData get(MinecraftServer server) {

        return server.overworld()
                .getDataStorage()
                .computeIfAbsent(

                        root -> {

                            EconomyData data = load(root);

                            if (data.migrated && !LegacyMode.ENABLED) {

                                throw new IllegalStateException(
                                        "Existing world requires Upgrade build"
                                );
                            }

                            return data;
                        },

                        () -> {

                            Path directory = server.getWorldPath(
                                    LevelResource.ROOT
                            );

                            Path accountFile = directory.resolve(
                                    "data/" + FILE + ".dat"
                            );

                            if (!Files.notExists(accountFile)) {

                                throw new IllegalStateException(
                                        "Existing economy data could not be loaded. "
                                                + "Check your backup and Upgrade build."
                                );
                            }

                            return new EconomyData(
                                    new Ledger()
                            );
                        },

                        FILE
                );
    }

    // =====================================================
    // PLAYER ACCOUNTS
    // =====================================================

    public void open(UUID id) {

        if (ledger.open(id)) {
            setDirty();
        }
    }

    public long balance(UUID id) {

        return ledger.balance(id);
    }

    public String status(UUID id, long now) {

        Bank.Position position = bank.get(id);

        return "Wallet "
                + Terron.display(balance(id))

                + " | Savings "
                + Terron.display(position.savings())

                + " | Loan due "
                + Terron.display(position.due(now))

                + " | Locked "
                + Terron.display(
                position.principal() * 2
        );
    }

    // =====================================================
    // ADMINISTRATION
    // =====================================================

    public long adjust(
            UUID id,
            long amount,
            boolean credit
    ) {

        long result = credit
                ? ledger.credit(id, amount)
                : ledger.debit(id, amount);

        log(
                id,
                (credit ? "+" : "-")
                        + Terron.display(amount)
                        + " adjustment"
        );

        return result;
    }

    // =====================================================
    // TRANSACTION HISTORY
    // =====================================================

    void log(UUID id, String message) {

        ArrayDeque<String> entries =
                history.computeIfAbsent(
                        id,
                        ignored -> new ArrayDeque<>()
                );

        if (entries.size() >= 12) {
            entries.removeFirst();
        }

        entries.addLast(
                message + " | "
                        + Terron.display(balance(id))
        );

        setDirty();
    }

    public List<String> recent(UUID id) {

        return List.copyOf(
                history.getOrDefault(
                        id,
                        new ArrayDeque<>()
                )
        );
    }

    // =====================================================
    // PLAYER PAYMENTS
    // =====================================================

    public void pay(
            UUID from,
            UUID to,
            long amount,
            String sender,
            String receiver
    ) {

        ledger.pay(
                from,
                to,
                amount
        );

        log(
                from,
                "-" + Terron.display(amount)
                        + " to " + receiver
        );

        log(
                to,
                "+" + Terron.display(amount)
                        + " from " + sender
        );
    }

    // =====================================================
    // BANKING
    // =====================================================

    public void banking(
            UUID id,
            String action,
            long amount,
            long now
    ) {

        long changed = bank.apply(
                id,
                action,
                amount,
                now
        );

        log(
                id,
                action + " " + Terron.display(changed)
        );
    }

    // =====================================================
    // PHYSICAL CASH
    // =====================================================

    public void cash(
            UUID id,
            int value,
            boolean deposit
    ) {

        if (deposit) {

            ledger.credit(id, value);

        } else {

            ledger.debit(id, value);
        }

        log(
                id,
                (deposit ? "Deposit " : "Withdraw ")
                        + Terron.display(value)
        );
    }

    // =====================================================
    // MARKET
    // =====================================================

    public void trade(
            UUID id,
            Market.Good good,
            Market.Quote quote
    ) {

        market.trade(
                good,
                ledger,
                id,
                quote
        );

        log(
                id,
                (quote.buy() ? "Buy " : "Sell ")
                        + good.id()
                        + " "
                        + Terron.display(quote.price())
        );
    }

    // =====================================================
    // ECONOMY REPORT
    // =====================================================

    String audit(long now) {

        BigInteger wallets = BigInteger.ZERO;
        BigInteger savings = BigInteger.ZERO;
        BigInteger loans = BigInteger.ZERO;
        BigInteger due = BigInteger.ZERO;

        for (long value : ledger.snapshot().values()) {

            wallets = wallets.add(
                    BigInteger.valueOf(value)
            );
        }

        for (Bank.Position position : bank.positions.values()) {

            savings = savings.add(
                    BigInteger.valueOf(position.savings())
            );

            loans = loans.add(
                    BigInteger.valueOf(position.principal())
            );

            due = due.add(
                    BigInteger.valueOf(position.due(now))
            );
        }

        return "Terron cents | Wallets " + wallets
                + " | Savings " + savings
                + " | Principal " + loans
                + " | Locked " + loans.shiftLeft(1)
                + " | Due " + due;
    }

    // =====================================================
    // SAVE WORLD DATA
    // =====================================================

    @Override
    public CompoundTag save(CompoundTag root) {

        CompoundTag accounts = new CompoundTag();

        ledger.snapshot().forEach((id, balance) ->

                accounts.putLong(
                        id.toString(),
                        balance
                )
        );

        root.putInt("Schema", SCHEMA);

        root.putBoolean(
                "TerminalPlaced",
                terminalPlaced
        );

        root.putBoolean(
                "Migrated",
                migrated
        );

        root.put("Accounts", accounts);

        root.put("Market", market.save());

        CompoundTag positions = new CompoundTag();

        bank.positions.forEach((id, position) ->

                positions.putLongArray(
                        id.toString(),
                        new long[]{
                                position.savings(),
                                position.principal(),
                                position.start()
                        }
                )
        );

        root.put("Bank", positions);

        CompoundTag events = new CompoundTag();

        history.forEach((id, lines) -> {

            ListTag list = new ListTag();

            lines.forEach(line ->

                    list.add(
                            StringTag.valueOf(line)
                    )
            );

            events.put(
                    id.toString(),
                    list
            );
        });

        root.put("History", events);

        return root;
    }

    // =====================================================
    // LOAD WORLD DATA
    // =====================================================

    static EconomyData load(CompoundTag root) {

        int schema = root.getInt("Schema");

        if (schema < 1
                || schema > SCHEMA
                || !root.contains(
                "Accounts",
                Tag.TAG_COMPOUND
        )) {

            throw new IllegalArgumentException(
                    "Unsupported economy data"
            );
        }

        boolean old = schema < SCHEMA;

        long rate = old ? 10 : 1;

        Map<UUID, Long> balances = new HashMap<>();

        addBalances(
                balances,
                root.getCompound("Accounts"),
                rate
        );

        // Convert old AUD cash wallet once.
        if (schema == 3) {

            addBalances(
                    balances,
                    root.getCompound("AudCents"),
                    1
            );
        }

        EconomyData data = new EconomyData(
                new Ledger(balances)
        );

        data.terminalPlaced =
                root.getBoolean("TerminalPlaced");

        data.migrated =
                old || root.getBoolean("Migrated");

        CompoundTag positions =
                root.getCompound("Bank");

        for (String key : positions.getAllKeys()) {

            long[] position =
                    positions.getLongArray(key);

            if (position.length != 3) {

                throw new IllegalArgumentException(
                        "Invalid bank position"
                );
            }

            data.bank.positions.put(
                    UUID.fromString(key),

                    new Bank.Position(
                            Math.multiplyExact(
                                    position[0],
                                    rate
                            ),

                            Math.multiplyExact(
                                    position[1],
                                    rate
                            ),

                            position[2]
                    )
            );
        }

        // Legacy market stock is discarded.
        if (old) {

            data.setDirty();

        } else {

            data.market.read(
                    root.getCompound("Market")
            );
        }

        CompoundTag events =
                root.getCompound("History");

        for (String key : events.getAllKeys()) {

            ListTag lines = events.getList(
                    key,
                    Tag.TAG_STRING
            );

            ArrayDeque<String> queue =
                    new ArrayDeque<>();

            int first = Math.max(
                    0,
                    lines.size() - 12
            );

            for (int i = first; i < lines.size(); i++) {

                queue.add(
                        (old ? "[Legacy] " : "")
                                + lines.getString(i)
                );
            }

            data.history.put(
                    UUID.fromString(key),
                    queue
            );
        }

        return data;
    }

    private static void addBalances(
            Map<UUID, Long> balances,
            CompoundTag tag,
            long rate
    ) {

        for (String key : tag.getAllKeys()) {

            UUID id = UUID.fromString(key);

            if (!id.toString().equals(key)
                    || !tag.contains(key, Tag.TAG_LONG)
                    || tag.getLong(key) < 0) {

                throw new IllegalArgumentException(
                        "Invalid account " + key
                );
            }

            long value = Math.multiplyExact(
                    tag.getLong(key),
                    rate
            );

            if (value % 5 != 0) {

                throw new IllegalArgumentException(
                        "Invalid cash balance"
                );
            }

            balances.merge(
                    id,
                    value,
                    Math::addExact
            );
        }
    }
}