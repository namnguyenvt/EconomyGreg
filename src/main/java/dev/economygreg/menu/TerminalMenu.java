package dev.economygreg.menu;

import dev.economygreg.economy.Market;
import dev.economygreg.economy.Terron;
import dev.economygreg.registry.LegacyMode;
import dev.economygreg.registry.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;

import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

final class TerminalMenu extends ChestMenu {

    private final ServerPlayer owner;

    private final boolean bank;

    private final BooleanSupplier valid;

    private final Runnable[] buttons =
            new Runnable[36];

    TerminalMenu(
            int id,
            ServerPlayer owner,
            boolean bank,
            BooleanSupplier valid
    ) {

        super(
                MenuType.GENERIC_9x4,
                id,
                owner.getInventory(),
                new SimpleContainer(36),
                4
        );

        this.owner = owner;
        this.bank = bank;
        this.valid = valid;

        refresh();
    }

    @Override
    public boolean stillValid(Player player) {

        return player == owner
                && owner.isAlive()
                && !owner.isSpectator()
                && valid.getAsBoolean();
    }

    @Override
    public ItemStack quickMoveStack(
            Player player,
            int index
    ) {

        return ItemStack.EMPTY;
    }

    @Override
    public void clicked(
            int slot,
            int button,
            ClickType type,
            Player player
    ) {

        if (!stillValid(player)) {
            return;
        }

        if (type == ClickType.PICKUP
                && button == 0
                && slot >= 0
                && slot < buttons.length
                && buttons[slot] != null) {

            try {

                buttons[slot].run();

                owner.displayClientMessage(
                        Component.literal(
                                Exchange.status(owner)
                        ),
                        true
                );

            } catch (
                    IllegalArgumentException
                    | ArithmeticException exception
            ) {

                owner.displayClientMessage(
                        Component.literal(
                                exception.getMessage()
                        ),
                        true
                );
            }
        }

        refresh();

        sendAllDataToRemote();
    }

    // =====================================================
    // CREATE A GUI BUTTON
    // =====================================================

    private void icon(
            int slot,
            Item item,
            String name,
            Runnable action
    ) {

        ItemStack stack = new ItemStack(item);

        stack.setHoverName(
                Component.literal(name)
        );

        getContainer().setItem(
                slot,
                stack
        );

        buttons[slot] = action;
    }

    // =====================================================
    // REFRESH INTERFACE
    // =====================================================

    private void refresh() {

        Arrays.fill(buttons, null);

        getContainer().clearContent();

        icon(
                34,
                Items.BOOK,
                Exchange.status(owner),
                () -> {}
        );

        if (bank) {

            atm();

        } else {

            market();
        }
    }

    // =====================================================
    // ATM INTERFACE
    // =====================================================

    private void atm() {

        var data = Exchange.data(owner);

        for (int i = 0; i < Terron.count(); i++) {

            final int index = i;

            int slot = i < 5
                    ? i
                    : i + 4;

            Item item = ModItems.cash(i);

            String value = Terron.display(
                    Terron.cents(i)
            );

            icon(
                    slot,
                    item,
                    "Withdraw " + value,

                    () -> Exchange.cash(
                            owner,
                            index,
                            1,
                            false
                    )
            );

            icon(
                    slot + 18,
                    item,
                    "Deposit " + value,

                    () -> Exchange.cash(
                            owner,
                            index,
                            1,
                            true
                    )
            );
        }

        icon(
                7,
                Items.CHEST,
                "Save Ŧ20",

                () -> data.banking(
                        owner.getUUID(),
                        "save",
                        2000,
                        Exchange.time(owner)
                )
        );

        icon(
                8,
                Items.HOPPER,
                "Draw Ŧ20",

                () -> data.banking(
                        owner.getUUID(),
                        "draw",
                        2000,
                        Exchange.time(owner)
                )
        );

        icon(
                16,
                Items.PAPER,
                "Borrow Ŧ10 | 1% daily interest",

                () -> data.banking(
                        owner.getUUID(),
                        "borrow",
                        1000,
                        Exchange.time(owner)
                )
        );

        icon(
                17,
                Items.EMERALD,
                "Repay full loan",

                () -> data.banking(
                        owner.getUUID(),
                        "repay",
                        0,
                        Exchange.time(owner)
                )
        );

        if (LegacyMode.ENABLED) {

            icon(
                    25,
                    Items.MAP,
                    "Redeem held legacy currency",

                    () -> Exchange.redeem(owner)
            );
        }
    }

    // =====================================================
    // TRADING TERMINAL
    // =====================================================

    private void market() {

        var data = Exchange.data(owner);

        for (int i = 0; i < Market.GOODS.size(); i++) {

            Market.Good good =
                    Market.GOODS.get(i);

            Market.Listing listing =
                    data.market.get(good);

            Item item = Exchange.resolve(good);

            if (item == Items.AIR || !listing.unlocked()) {

                String message = item == Items.AIR
                        ? "Missing " + good.id()
                        : "Locked";

                icon(
                        i,
                        Items.BARRIER,
                        good.group() + " | " + message,
                        null
                );

                continue;
            }

            for (boolean buy : new boolean[]{true, false}) {

                Market.Quote quote =
                        listing.quote(good, buy);

                boolean blocked = buy
                        ? listing.stock() == 0
                        : listing.stock() >= listing.cap();

                String action;

                if (blocked) {

                    action = buy
                            ? "Sold out"
                            : "Warehouse full";

                } else {

                    action = (buy ? "Buy " : "Sell ")
                            + Terron.display(
                            quote.price()
                    );
                }

                String name = action
                        + " | " + good.id()
                        + " | " + listing.stock()
                        + "/" + listing.cap();

                int slot = i + (buy ? 0 : 9);

                icon(
                        slot,
                        item,
                        name,

                        blocked
                                ? null
                                : () -> Exchange.exchange(
                                owner,
                                item,
                                1,
                                buy,

                                () -> data.trade(
                                        owner.getUUID(),
                                        good,
                                        quote
                                )
                        )
                );
            }
        }

        icon(
                22,
                Items.CLOCK,
                "Refresh market prices",
                () -> {}
        );
    }
}