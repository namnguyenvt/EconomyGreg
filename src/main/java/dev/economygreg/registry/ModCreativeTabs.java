package dev.economygreg.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {

    private ModCreativeTabs() {
    }

    // Creative tab registry
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(
                    Registries.CREATIVE_MODE_TAB,
                    "economygreg"
            );

    // ==========================================
    // ECONOMYGREG - ITEMS
    // ==========================================

    public static final RegistryObject<CreativeModeTab> ITEMS =
            TABS.register(
                    "items",
                    () -> CreativeModeTab.builder()

                            .title(Component.translatable(
                                    "item_group.economygreg.items"
                            ))

                            .icon(() -> new ItemStack(
                                    ModItems.cash(0)
                            ))

                            .displayItems((params, output) ->
                                    fill(output, false)
                            )

                            .build()
            );

    // ==========================================
    // ECONOMYGREG - BLOCKS
    // ==========================================

    public static final RegistryObject<CreativeModeTab> BLOCKS =
            TABS.register(
                    "blocks",
                    () -> CreativeModeTab.builder()

                            .title(Component.translatable(
                                    "item_group.economygreg.blocks"
                            ))

                            .icon(() -> new ItemStack(
                                    ModBlocks.ATM.get()
                            ))

                            .displayItems((params, output) ->
                                    fill(output, true)
                            )

                            .build()
            );

    // ==========================================
    // AUTOMATIC CONTENT CLASSIFICATION
    // ==========================================

    private static void fill(
            CreativeModeTab.Output output,
            boolean blocks
    ) {

        for (var entry : ModItems.entries()) {

            var item = entry.get();

            if ((item instanceof BlockItem) == blocks) {

                output.accept(item);
            }
        }
    }

    // ==========================================
    // REGISTRATION
    // ==========================================

    public static void register(IEventBus eventBus) {

        TABS.register(eventBus);
    }
}