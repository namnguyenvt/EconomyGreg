package dev.economygreg.registry;

import dev.economygreg.economy.Terron;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModItems {

    private ModItems() {
    }

    // ==========================================
    // ITEM REGISTRY
    // ==========================================

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(
                    ForgeRegistries.ITEMS,
                    "economygreg"
            );

    // ==========================================
    // CURRENT CURRENCY
    // ==========================================

    private static final List<RegistryObject<Item>> CASH =
            new ArrayList<>();

    // ==========================================
    // LEGACY CURRENCY
    // ==========================================

    private static final Map<String, RegistryObject<Item>> LEGACY =
            new LinkedHashMap<>();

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
    // TERRON CURRENCY REGISTRATION
    // ==========================================

    private static void registerTerrons() {

        for (int cents : Terron.denominations()) {

            String itemId = Terron.item(cents);

            CASH.add(registerItem(itemId));
        }
    }

    // ==========================================
    // LEGACY CURRENCY REGISTRATION
    // ==========================================

    private static void registerLegacyCurrency() {

        for (int cents : Terron.denominations()) {

            String id = Terron.item(cents)
                    .replace("terron_", "aud_");

            LEGACY.put(id, registerItem(id));
        }

        for (String id : Terron.oldMetals()) {

            LEGACY.put(id, registerItem(id));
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

    public static Map<String, RegistryObject<Item>> legacy() {

        return Collections.unmodifiableMap(LEGACY);
    }

    // ==========================================
    // MAIN REGISTRATION
    // ==========================================

    public static void register(IEventBus eventBus) {

        registerTerrons();

        if (LegacyMode.ENABLED) {

            registerLegacyCurrency();
        }

        registerBlockItems();

        ITEMS.register(eventBus);
    }
}