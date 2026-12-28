package dev.economygreg;

import dev.economygreg.command.EconomyCommands;
import dev.economygreg.economy.Operations;
import dev.economygreg.menu.Exchange;
import dev.economygreg.registry.ModBlocks;
import dev.economygreg.registry.ModCreativeTabs;
import dev.economygreg.registry.ModItems;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("economygreg")
public final class EconomyGreg {

    public static final String SHOP = "economygreg.shop";

    public EconomyGreg() {

        var modEventBus =
                FMLJavaModLoadingContext.get()
                        .getModEventBus();

        // ======================================
        // MOD REGISTRIES
        // ======================================

        ModBlocks.register(modEventBus);

        ModItems.register(modEventBus);

        ModCreativeTabs.register(modEventBus);

        // ======================================
        // SERVER EVENTS
        // ======================================

        MinecraftForge.EVENT_BUS.addListener(
                Operations::started
        );

        MinecraftForge.EVENT_BUS.addListener(
                this::login
        );

        MinecraftForge.EVENT_BUS.addListener(
                EconomyCommands::register
        );

        MinecraftForge.EVENT_BUS.addListener(
                this::shop
        );
    }

    // ==========================================
    // PLAYER LOGIN
    // ==========================================

    private void login(
            PlayerEvent.PlayerLoggedInEvent event
    ) {

        if (event.getEntity() instanceof ServerPlayer player) {

            Exchange.data(player)
                    .open(player.getUUID());
        }
    }

    // ==========================================
    // VILLAGER SHOP
    // ==========================================

    private void shop(
            PlayerInteractEvent.EntityInteract event
    ) {

        if (event.getTarget() instanceof Villager villager
                && villager.getTags().contains(SHOP)
                && event.getEntity() instanceof ServerPlayer player) {

            event.setCancellationResult(
                    InteractionResult.SUCCESS
            );

            event.setCanceled(true);

            Exchange.open(
                    player,
                    false,
                    () -> villager.isAlive()
                            && villager.level() == player.level()
                            && player.distanceToSqr(villager) <= 36
                            && villager.getTags().contains(SHOP)
            );
        }
    }
}