package dev.economygreg.registry;

import dev.economygreg.economy.Terron;
import dev.economygreg.client.wallet.item.Wallet;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class ModItems {

    private ModItems() {}

    // ==========================================
    // ITEM REGISTRY
    // ==========================================

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(
                    ForgeRegistries.ITEMS,
                    "economygreg"
            );

    // ==========================================
    // TERRON CURRENCY
    // ==========================================

    private static final List<RegistryObject<Item>> CASH =
            new ArrayList<>();

    // ==========================================
    // WALLETS
    // ==========================================

    private static final List<RegistryObject<Item>> WALLET =
            new ArrayList<>();

    // ==========================================
    // GENERIC ITEM REGISTRATION
    // ==========================================

    private static RegistryObject<Item> registerItem(
            String id
    ) {

        return ITEMS.register(
                id,
                () -> new Item(
                        new Item.Properties()
                                .stacksTo(64)
                )
        );
    }

    // ==========================================
    // NON-STACKABLE ITEM REGISTRATION
    // ==========================================

    private static RegistryObject<Item> specialRegisterItem(
            String id
    ) {

        return ITEMS.register(
                id,
                () -> new Item(
                        new Item.Properties()
                                .stacksTo(1)
                )
        );
    }

    // ==========================================
    // TERRON CURRENCY REGISTRATION
    // ==========================================

    private static void registerTerrons() {

        for (int cents : Terron.denominations()) {

            String itemId = Terron.item(cents);

            CASH.add(
                    registerItem(itemId)
            );
        }
    }

    // ==========================================
    // WALLET REGISTRATION
    // ==========================================

    private static void registerWallets() {

        for (String tier : Wallet.WALLET_TIERS) {

            String itemName = tier + "_wallet";

            WALLET.add(
                    specialRegisterItem(itemName)
            );
        }
    }

    // ==========================================
    // BLOCK ITEM REGISTRATION
    // ==========================================

    private static void registerBlockItems() {

        // ATM
        ITEMS.register(
                "atm",
                () -> new BlockItem(
                        ModBlocks.ATM.get(),
                        new Item.Properties()
                )
        );

        // Trading Terminal
        ITEMS.register(
                "trading_terminal",
                () -> new BlockItem(
                        ModBlocks.TERMINAL.get(),
                        new Item.Properties()
                )
        );
    }

    // ==========================================
    // CREATIVE TAB ACCESS
    // ==========================================

    static Collection<RegistryObject<Item>> entries() {

        return ITEMS.getEntries();
    }

    // ==========================================
    // CURRENCY ACCESS
    // ==========================================

    public static Item cash(int index) {

        return CASH.get(index).get();
    }

    // ==========================================
    // MAIN REGISTRATION
    // ==========================================

    public static void register(
            IEventBus eventBus
    ) {

        registerTerrons();

        registerWallets();

        registerBlockItems();

        ITEMS.register(eventBus);
    }
}