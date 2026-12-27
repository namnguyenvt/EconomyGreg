package dev.economygreg.registry;

import dev.economygreg.block.StationBlock;

import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {

    private ModBlocks() {
    }

    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(
                    ForgeRegistries.BLOCKS,
                    "economygreg"
            );

    public static final RegistryObject<Block> ATM =
            BLOCKS.register(
                    "atm",
                    () -> new StationBlock(true)
            );

    public static final RegistryObject<Block> TERMINAL =
            BLOCKS.register(
                    "trading_terminal",
                    () -> new StationBlock(false)
            );

    public static void register(IEventBus eventBus) {

        BLOCKS.register(eventBus);
    }
}