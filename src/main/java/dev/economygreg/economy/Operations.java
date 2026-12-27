package dev.economygreg.economy;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;

import dev.economygreg.menu.Exchange;
import dev.economygreg.registry.LegacyMode;
import dev.economygreg.registry.ModBlocks;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;

import net.minecraftforge.event.server.ServerStartedEvent;

import org.slf4j.Logger;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class Operations {

    private static final Logger LOGGER =
            LogUtils.getLogger();

    private Operations() {
    }

    public static void started(ServerStartedEvent event) {

        var server = event.getServer();

        EconomyData data = EconomyData.get(server);

        if (data.migrated && !LegacyMode.ENABLED) {

            throw new IllegalStateException(
                    "RC2 world detected. Install the Upgrade build."
            );
        }

        ServerLevel world = server.overworld();

        LOGGER.info(
                "[Terron] {}",
                data.audit(world.getGameTime())
        );

        for (Market.Good good : Market.GOODS) {

            if (Exchange.resolve(good) == Items.AIR) {

                LOGGER.warn(
                        "[Terron] Missing market item {}",
                        good.id()
                );
            }
        }

        if (!data.terminalPlaced && !place(world, data)) {

            LOGGER.warn(
                    "[Terron] Could not place spawn terminal"
            );
        }
    }

    // =====================================================
    // SPAWN TERMINAL
    // =====================================================

    static boolean place(
            ServerLevel world,
            EconomyData data
    ) {

        if (data.terminalPlaced) {
            return true;
        }

        BlockPos spawn = world.getSharedSpawnPos();

        for (int radius = 2; radius <= 6; radius++) {

            for (int x = -radius; x <= radius; x++) {

                for (int z = -radius; z <= radius; z++) {

                    if (Math.max(
                            Math.abs(x),
                            Math.abs(z)
                    ) != radius) {

                        continue;
                    }

                    for (int y : new int[]{
                            0, 1, -1, 2, -2, 3, -3
                    }) {

                        BlockPos pos = spawn.offset(
                                x,
                                y,
                                z
                        );

                        if (!world.hasChunkAt(pos)) {
                            continue;
                        }

                        if (!world.getWorldBorder()
                                .isWithinBounds(pos)) {
                            continue;
                        }

                        boolean floorIsSolid =
                                world.getBlockState(pos.below())
                                        .isFaceSturdy(
                                                world,
                                                pos.below(),
                                                Direction.UP
                                        );

                        if (world.isEmptyBlock(pos)
                                && world.isEmptyBlock(pos.above())
                                && floorIsSolid) {

                            boolean placed =
                                    world.setBlockAndUpdate(
                                            pos,
                                            ModBlocks.TERMINAL
                                                    .get()
                                                    .defaultBlockState()
                                    );

                            if (placed) {

                                data.terminalPlaced = true;

                                data.setDirty();

                                LOGGER.info(
                                        "[Terron] Spawn terminal placed at {}",
                                        pos
                                );

                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    // =====================================================
    // MARKET ADMIN COMMANDS
    // =====================================================

    public static LiteralArgumentBuilder<CommandSourceStack>
    controls() {

        var root = literal("market");

        root.then(
                literal("report").executes(context -> {

                    CommandSourceStack source =
                            context.getSource();

                    EconomyData data =
                            EconomyData.get(source.getServer());

                    long week = Market.week();

                    tell(
                            source,
                            data.audit(
                                    source.getServer()
                                            .overworld()
                                            .getGameTime()
                            )
                    );

                    for (Market.Good good : Market.GOODS) {

                        Market.Listing listing =
                                data.market.get(good);

                        String state;

                        if (Exchange.resolve(good) == Items.AIR) {

                            state = "Missing";

                        } else {

                            state = listing.unlocked()
                                    ? "Open"
                                    : "Locked";
                        }

                        tell(
                                source,

                                good.group()
                                        + " | " + state
                                        + " | Stock "
                                        + listing.stock()
                                        + "/"
                                        + listing.cap()
                                        + " | This week "
                                        + Terron.display(
                                        listing.net(week)
                                )
                                        + " | Last week "
                                        + Terron.display(
                                        listing.net(week - 1)
                                )
                        );
                    }

                    return 1;
                })
        );

        for (String action : new String[]{
                "unlock",
                "lock",
                "cap"
        }) {

            var subcommand = literal(action);

            for (Market.Good good : Market.GOODS) {

                var group = literal(good.group());

                if (action.equals("cap")) {

                    group.then(
                            argument(
                                    "units",
                                    IntegerArgumentType.integer(1, 128)
                            ).executes(context ->

                                    change(
                                            context.getSource(),
                                            good,
                                            action,

                                            IntegerArgumentType.getInteger(
                                                    context,
                                                    "units"
                                            )
                                    )
                            )
                    );

                } else {

                    group.executes(context ->

                            change(
                                    context.getSource(),
                                    good,
                                    action,
                                    0
                            )
                    );
                }

                subcommand.then(group);
            }

            root.then(subcommand);
        }

        return root;
    }

    private static int change(
            CommandSourceStack source,
            Market.Good good,
            String action,
            int cap
    ) {

        EconomyData data = EconomyData.get(
                source.getServer()
        );

        Market.Listing listing =
                data.market.get(good);

        if (action.equals("unlock")
                && Exchange.resolve(good) == Items.AIR) {

            source.sendFailure(
                    Component.literal(
                            "Missing item " + good.id()
                    )
            );

            return 0;
        }

        if (action.equals("cap")) {

            listing.limit(cap);

        } else {

            listing.unlock(
                    action.equals("unlock")
            );
        }

        data.setDirty();

        tell(
                source,

                good.group()
                        + " | Open "
                        + listing.unlocked()
                        + " | Stock "
                        + listing.stock()
                        + "/"
                        + listing.cap()
        );

        return 1;
    }

    private static void tell(
            CommandSourceStack source,
            String message
    ) {

        source.sendSuccess(
                () -> Component.literal(message),
                false
        );
    }
}