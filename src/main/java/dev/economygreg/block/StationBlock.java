package dev.economygreg.block;

import dev.economygreg.menu.Exchange;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class StationBlock extends Block {

    private final boolean bank;

    public StationBlock(boolean bank) {

        super(Properties.of().strength(3.0F, 6.0F));

        this.bank = bank;
    }

    @Override
    public InteractionResult use(
            BlockState state,
            Level world,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {

        if (player instanceof ServerPlayer sp) {

            Exchange.open(sp, bank, () ->
                    sp.level() == world
                            && world.getBlockState(pos).is(this)
                            && sp.distanceToSqr(
                            pos.getX() + 0.5,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5
                    ) <= 64
            );
        }

        return InteractionResult.sidedSuccess(world.isClientSide());
    }
}