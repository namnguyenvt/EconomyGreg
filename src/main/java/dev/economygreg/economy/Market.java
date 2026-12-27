package dev.economygreg.economy;

import net.minecraft.nbt.CompoundTag;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class Market {

    public record Good(
            String group,
            String id,
            int base
    ) {}

    public static final List<Good> GOODS = List.of(

            new Good(
                    "gathering",
                    "tfc:straw",
                    30
            ),

            new Good(
                    "fibre",
                    "tfc:jute_fiber",
                    80
            ),

            new Good(
                    "pottery",
                    "tfc:fire_clay",
                    140
            ),

            new Good(
                    "weaving",
                    "tfc:burlap_cloth",
                    480
            ),

            new Good(
                    "woodworking",
                    "gtceu:wood_plate",
                    60
            ),

            new Good(
                    "copper",
                    "gtceu:copper_plate",
                    600
            ),

            new Good(
                    "bronze",
                    "gtceu:bronze_plate",
                    900
            ),

            new Good(
                    "steel",
                    "gtceu:steel_plate",
                    1800
            ),

            new Good(
                    "rubber",
                    "gtceu:rubber_plate",
                    1050
            )
    );

    static long week() {

        return Math.floorDiv(
                LocalDate.now(ZoneOffset.UTC)
                        .toEpochDay() + 3,
                7
        );
    }

    // Price paid by a player purchasing an item.
    static int ask(int base, int stock) {

        return ((base * (192 - stock) + 639) / 640) * 5;
    }

    // Price received by a player selling an item.
    static int bid(int base, int stock) {

        return ask(base, stock + 1) * 7 / 50 * 5;
    }

    public record Quote(
            int stock,
            int price,
            boolean buy,
            long revision
    ) {}

    public static final class Listing {

        private int stock = 0;

        private int cap = 128;

        private boolean unlocked = false;

        private long revision = 0;

        private final Map<Long, Long> payouts =
                new HashMap<>();

        public int stock() {
            return stock;
        }

        public int cap() {
            return cap;
        }

        public boolean unlocked() {
            return unlocked;
        }

        void unlock(boolean enabled) {

            unlocked = enabled;
            revision++;
        }

        void limit(int amount) {

            if (amount < 1 || amount > 128) {

                throw new IllegalArgumentException(
                        "Stock limit must be between 1 and 128"
                );
            }

            cap = amount;
            revision++;
        }

        long net(long week) {

            return payouts.getOrDefault(week, 0L);
        }

        public Quote quote(Good good, boolean buy) {

            int price = buy
                    ? ask(good.base(), stock)
                    : bid(good.base(), stock);

            return new Quote(
                    stock,
                    price,
                    buy,
                    revision
            );
        }

        private void settle(
                Good good,
                Ledger ledger,
                UUID player,
                Quote quote,
                long week
        ) {

            if (!unlocked) {

                throw new IllegalArgumentException(
                        "Market locked by operator"
                );
            }

            if (!quote(good, quote.buy()).equals(quote)) {

                throw new IllegalArgumentException(
                        "Price changed. Refresh your market"
                );
            }

            if (quote.buy() && stock == 0) {

                throw new IllegalArgumentException(
                        "Sold out"
                );
            }

            if (!quote.buy() && stock >= cap) {

                throw new IllegalArgumentException(
                        "Warehouse full"
                );
            }

            long next = Math.addExact(
                    net(week),
                    quote.buy()
                            ? -quote.price()
                            : quote.price()
            );

            if (quote.buy()) {

                ledger.debit(
                        player,
                        quote.price()
                );

                stock--;

            } else {

                ledger.credit(
                        player,
                        quote.price()
                );

                stock++;
            }

            revision++;

            payouts.put(week, next);

            payouts.keySet().removeIf(
                    previousWeek -> previousWeek < week - 12
            );
        }
    }

    private final Map<Good, Listing> listings =
            new LinkedHashMap<>();

    Market() {

        for (Good good : GOODS) {
            listings.put(good, new Listing());
        }
    }

    public Listing get(Good good) {

        return Objects.requireNonNull(
                listings.get(good)
        );
    }

    void trade(
            Good good,
            Ledger wallet,
            UUID player,
            Quote quote
    ) {

        get(good).settle(
                good,
                wallet,
                player,
                quote,
                week()
        );
    }

    CompoundTag save() {

        CompoundTag all = new CompoundTag();

        listings.forEach((good, listing) -> {

            CompoundTag row = new CompoundTag();

            CompoundTag weeks = new CompoundTag();

            row.putInt("Count", listing.stock);
            row.putInt("Cap", listing.cap);
            row.putBoolean("Open", listing.unlocked);

            listing.payouts.forEach((key, value) ->

                    weeks.putLong(
                            key.toString(),
                            value
                    )
            );

            row.put("Net", weeks);

            all.put(good.id(), row);
        });

        return all;
    }

    void read(CompoundTag all) {

        listings.forEach((good, listing) -> {

            if (!all.contains(good.id())) {
                return;
            }

            CompoundTag row =
                    all.getCompound(good.id());

            listing.stock = row.getInt("Count");

            if (listing.stock < 0 || listing.stock > 128) {

                throw new IllegalArgumentException(
                        "Invalid saved market stock"
                );
            }

            listing.limit(
                    row.getInt("Cap")
            );

            listing.unlock(
                    row.getBoolean("Open")
            );

            CompoundTag weeks =
                    row.getCompound("Net");

            for (String key : weeks.getAllKeys()) {

                listing.payouts.put(
                        Long.parseLong(key),
                        weeks.getLong(key)
                );
            }
        });
    }
}