package dev.economygreg.menu;

import dev.economygreg.economy.EconomyData;
import dev.economygreg.economy.Market;
import dev.economygreg.economy.Terron;
import dev.economygreg.registry.ModItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

public final class Exchange {

    private Exchange() {
    }

    // =====================================================
    // ITEM LOOKUP
    // =====================================================

    public static Item resolve(Market.Good good) {

        return BuiltInRegistries.ITEM.getOptional(
                new ResourceLocation(good.id())
        ).orElse(Items.AIR);
    }

    // =====================================================
    // ECONOMY ACCESS
    // =====================================================

    public static EconomyData data(ServerPlayer player) {

        return EconomyData.get(
                player.serverLevel().getServer()
        );
    }

    public static long time(ServerPlayer player) {

        return player.serverLevel()
                .getServer()
                .overworld()
                .getGameTime();
    }

    public static String status(ServerPlayer player) {

        return data(player).status(
                player.getUUID(),
                time(player)
        );
    }

    // =====================================================
    // INVENTORY EXCHANGE
    // =====================================================

    static void exchange(
            ServerPlayer player,
            Item item,
            int count,
            boolean receive,
            Runnable settle
    ) {

        if (player.isCreative() || player.isSpectator()) {

            throw new IllegalArgumentException(
                    "Use survival mode to trade"
            );
        }

        var slots = player.getInventory().items;

        ItemStack unit = new ItemStack(item);

        int[] before = new int[slots.size()];

        for (int i = 0; i < slots.size(); i++) {

            ItemStack stack = slots.get(i);

            if (stack.isEmpty()) {

                before[i] = 0;

            } else if (
                    ItemStack.isSameItemSameTags(
                            stack,
                            unit
                    )
            ) {

                before[i] = stack.getCount();

            } else {

                before[i] = -1;
            }
        }

        int[] after = StackPlan.plan(
                before,
                unit.getMaxStackSize(),
                count,
                receive
        );

        ItemStack[] pending =
                new ItemStack[slots.size()];

        for (int i = 0; i < slots.size(); i++) {

            if (before[i] == after[i]) {
                continue;
            }

            ItemStack next = before[i] == 0
                    ? unit.copy()
                    : slots.get(i).copy();

            next.setCount(after[i]);

            pending[i] = next.isEmpty()
                    ? ItemStack.EMPTY
                    : next;
        }

        // Validate and settle money before changing slots.
        settle.run();

        for (int i = 0; i < slots.size(); i++) {

            if (pending[i] != null) {
                slots.set(i, pending[i]);
            }
        }

        player.getInventory().setChanged();
    }

    // =====================================================
    // DEPOSIT AND WITHDRAW
    // =====================================================

    public static void cash(
            ServerPlayer player,
            int index,
            int count,
            boolean deposit
    ) {

        int cents = Terron.value(
                index,
                count
        );

        exchange(
                player,
                ModItems.cash(index),
                count,
                !deposit,

                () -> data(player).cash(
                        player.getUUID(),
                        cents,
                        deposit
                )
        );
    }

    // =====================================================
    // LEGACY CURRENCY REDEMPTION
    // =====================================================

    public static void redeem(ServerPlayer player) {

        ItemStack held = player.getMainHandItem();

        for (var entry : ModItems.legacy().entrySet()) {

            if (held.is(entry.getValue().get())) {

                if (player.isCreative()
                        || player.isSpectator()) {

                    throw new IllegalArgumentException(
                            "Redeem in survival mode"
                    );
                }

                int count = held.getCount();

                if (count < 1
                        || count > held.getMaxStackSize()) {

                    throw new IllegalArgumentException(
                            "Invalid currency stack"
                    );
                }

                int amount = Math.multiplyExact(
                        count,
                        Terron.legacyValue(
                                entry.getKey()
                        )
                );

                data(player).cash(
                        player.getUUID(),
                        amount,
                        true
                );

                held.shrink(count);

                player.getInventory().setChanged();

                return;
            }
        }

        throw new IllegalArgumentException(
                "Hold RC2 currency in your main hand"
        );
    }

    // =====================================================
    // OPEN MENU
    // =====================================================

    public static void open(
            ServerPlayer player,
            boolean bank,
            BooleanSupplier valid
    ) {

        if (player.isSpectator()) {
            return;
        }

        player.openMenu(
                new SimpleMenuProvider(

                        (id, inventory, who) ->
                                new TerminalMenu(
                                        id,
                                        player,
                                        bank,
                                        valid
                                ),

                        Component.literal(
                                bank
                                        ? "Terron ATM"
                                        : "Terron Market"
                        )
                )
        );
    }
}