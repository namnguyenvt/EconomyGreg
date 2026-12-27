package dev.economygreg.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import dev.economygreg.EconomyGreg;
import dev.economygreg.economy.Operations;
import dev.economygreg.economy.Terron;
import dev.economygreg.menu.Exchange;
import dev.economygreg.registry.LegacyMode;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;

import net.minecraftforge.event.RegisterCommandsEvent;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class EconomyCommands {

    private EconomyCommands() {
    }

    // =====================================================
    // REGISTER COMMANDS
    // =====================================================

    public static void register(RegisterCommandsEvent event) {

        var root = literal("economygreg")

                .executes(context ->

                        tell(
                                context.getSource(),
                                "EconomyGreg Terron | balance, history, "
                                        + "pay, bank, withdraw, deposit, "
                                        + "market, admin"
                        )
                );

        // Balance
        root.then(
                literal("balance").executes(context ->

                        tell(
                                context.getSource(),
                                Exchange.status(
                                        player(context)
                                )
                        )
                )
        );

        // Transaction history
        root.then(
                literal("history").executes(context -> {

                    ServerPlayer player = player(context);

                    var history = Exchange.data(player)
                            .recent(player.getUUID());

                    String message = history.isEmpty()
                            ? "No transactions"
                            : String.join("\n", history);

                    return tell(
                            context.getSource(),
                            message
                    );
                })
        );

        // Market
        root.then(
                literal("market").executes(context -> {

                    Exchange.open(
                            player(context),
                            false,
                            () -> true
                    );

                    return 1;
                })
        );

        // Player payments
        root.then(target("pay"));

        // Banking
        root.then(bankCommands());

        // Physical money
        root.then(cashCommands(false));
        root.then(cashCommands(true));

        // Legacy redemption
        if (LegacyMode.ENABLED) {

            root.then(
                    literal("redeem").executes(context -> {

                        ServerPlayer player = player(context);

                        return attempt(
                                context.getSource(),
                                () -> Exchange.redeem(player),
                                player
                        );
                    })
            );
        }

        // Administrator commands
        root.then(
                literal("admin")

                        .requires(
                                source -> source.hasPermission(2)
                        )

                        .then(target("give"))

                        .then(target("take"))

                        .then(Operations.controls())

                        .then(
                                literal("shop")
                                        .executes(
                                                EconomyCommands::spawnShop
                                        )
                        )
        );

        event.getDispatcher().register(root);
    }

    // =====================================================
    // BANK COMMANDS
    // =====================================================

    private static LiteralArgumentBuilder<CommandSourceStack>
    bankCommands() {

        var bank = literal("bank")

                .executes(context -> {

                    Exchange.open(
                            player(context),
                            true,
                            () -> true
                    );

                    return 1;
                });

        for (String action : new String[]{
                "save",
                "draw",
                "borrow",
                "repay"
        }) {

            var command = literal(action);

            if (action.equals("repay")) {

                command.executes(context ->

                        banking(
                                context,
                                action,
                                0
                        )
                );

            } else {

                command.then(
                        argument(
                                "amount",
                                StringArgumentType.word()
                        ).executes(context ->

                                banking(
                                        context,
                                        action,
                                        amount(context)
                                )
                        )
                );
            }

            bank.then(command);
        }

        return bank;
    }

    private static int banking(
            CommandContext<CommandSourceStack> context,
            String action,
            long amount
    ) throws CommandSyntaxException {

        ServerPlayer player = player(context);

        return attempt(
                context.getSource(),

                () -> Exchange.data(player).banking(
                        player.getUUID(),
                        action,
                        amount,
                        Exchange.time(player)
                ),

                player
        );
    }

    // =====================================================
    // CASH COMMANDS
    // =====================================================

    private static LiteralArgumentBuilder<CommandSourceStack>
    cashCommands(boolean deposit) {

        var command = literal(
                deposit ? "deposit" : "withdraw"
        );

        for (int i = 0; i < Terron.count(); i++) {

            final int index = i;

            String denomination = Terron.key(
                    Terron.cents(index)
            );

            command.then(

                    literal(denomination)

                            .then(
                                    argument(
                                            "count",

                                            IntegerArgumentType.integer(
                                                    1,
                                                    64
                                            )
                                    ).executes(context -> {

                                        ServerPlayer player =
                                                player(context);

                                        int count =
                                                IntegerArgumentType.getInteger(
                                                        context,
                                                        "count"
                                                );

                                        return attempt(
                                                context.getSource(),

                                                () -> Exchange.cash(
                                                        player,
                                                        index,
                                                        count,
                                                        deposit
                                                ),

                                                player
                                        );
                                    })
                            )
            );
        }

        return command;
    }

    // =====================================================
    // PAYMENT AND ADMIN BALANCE COMMANDS
    // =====================================================

    private static LiteralArgumentBuilder<CommandSourceStack>
    target(String action) {

        return literal(action)

                .then(
                        argument(
                                "player",
                                EntityArgument.player()
                        )

                                .then(
                                        argument(
                                                "amount",
                                                StringArgumentType.word()
                                        )

                                                .executes(context ->

                                                        transaction(
                                                                context,
                                                                action
                                                        )
                                                )
                                )
                );
    }

    private static int transaction(
            CommandContext<CommandSourceStack> context,
            String action
    ) throws CommandSyntaxException {

        CommandSourceStack source = context.getSource();

        ServerPlayer target = EntityArgument.getPlayer(
                context,
                "player"
        );

        long amount = amount(context);

        var data = Exchange.data(target);

        if (action.equals("pay")) {

            ServerPlayer sender = player(context);

            return attempt(
                    source,

                    () -> {

                        data.pay(
                                sender.getUUID(),
                                target.getUUID(),
                                amount,
                                sender.getScoreboardName(),
                                target.getScoreboardName()
                        );

                        target.sendSystemMessage(
                                Component.literal(
                                        "Received "
                                                + Terron.display(amount)
                                                + " from "
                                                + sender.getScoreboardName()
                                )
                        );
                    },

                    sender
            );
        }

        return attempt(
                source,

                () -> data.adjust(
                        target.getUUID(),
                        amount,
                        action.equals("give")
                ),

                target
        );
    }

    // =====================================================
    // CREATE NPC SHOP
    // =====================================================

    private static int spawnShop(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {

        ServerPlayer player = player(context);

        Villager villager = new Villager(
                EntityType.VILLAGER,
                player.serverLevel()
        );

        villager.moveTo(
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                0
        );

        villager.setNoAi(true);

        villager.setPersistenceRequired();

        villager.setCustomName(
                Component.literal("Terron Exchange Clerk")
        );

        villager.setCustomNameVisible(true);

        villager.addTag(EconomyGreg.SHOP);

        boolean spawned = player.serverLevel()
                .addFreshEntity(villager);

        if (!spawned) {

            return fail(
                    context.getSource(),
                    "Cannot spawn exchange clerk"
            );
        }

        return tell(
                context.getSource(),
                "Exchange clerk placed"
        );
    }

    // =====================================================
    // INPUT VALIDATION
    // =====================================================

    private static long amount(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {

        try {

            return Terron.parse(
                    StringArgumentType.getString(
                            context,
                            "amount"
                    )
            );

        } catch (
                IllegalArgumentException
                | ArithmeticException exception
        ) {

            throw new SimpleCommandExceptionType(
                    Component.literal(
                            "Use a positive amount in 5¢ increments, "
                                    + "for example 12.55"
                    )
            ).create();
        }
    }

    private static ServerPlayer player(
            CommandContext<CommandSourceStack> context
    ) throws CommandSyntaxException {

        return context.getSource()
                .getPlayerOrException();
    }

    // =====================================================
    // RESPONSE HANDLING
    // =====================================================

    private static int attempt(
            CommandSourceStack source,
            Runnable action,
            ServerPlayer player
    ) {

        try {

            action.run();

            return tell(
                    source,
                    player.getScoreboardName()
                            + " | "
                            + Exchange.status(player)
            );

        } catch (ArithmeticException exception) {

            return fail(
                    source,
                    "Balance limit exceeded"
            );

        } catch (IllegalArgumentException exception) {

            return fail(
                    source,
                    exception.getMessage()
            );
        }
    }

    private static int tell(
            CommandSourceStack source,
            String message
    ) {

        source.sendSuccess(
                () -> Component.literal(message),
                false
        );

        return 1;
    }

    private static int fail(
            CommandSourceStack source,
            String message
    ) {

        source.sendFailure(
                Component.literal(message)
        );

        return 0;
    }
}