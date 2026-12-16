package com.abrinsky.brineworks.item;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.hydrology.DeicingLogic;
import com.abrinsky.brineworks.hydrology.DeicingProtectionTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Mineral salt crystals harvested from solar evaporation or desalination.
 * Right-clicking snow layers, snow blocks, or ice melts a clean 3x3 walkway patch.
 */
public class SaltItem extends Item {
    public SaltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!BrineworksConfig.SERVER.enableSaltDeicing.get()) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos center = context.getClickedPos();
        if (!level.isInWorldBounds(center) || !level.isLoaded(center)) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        Direction face = context.getClickedFace();
        ItemStack stack = context.getItemInHand();
        if (player != null && (!player.getAbilities().mayBuild || !level.mayInteract(player, center) || !player.mayUseItemAt(center, face, stack))) {
            return InteractionResult.PASS;
        }

        BlockState clickedState = level.getBlockState(center);
        if (!isMeltableState(clickedState)) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        int radius = BrineworksConfig.SERVER.deicingRadius.get();
        int protectionTicks = BrineworksConfig.SERVER.deicingProtectionTicks.get();
        long now = level.getGameTime();
        List<DeicingLogic.Offset> offsets = DeicingLogic.computePatchOffsets(radius);

        int meltedCount = 0;
        for (DeicingLogic.Offset offset : offsets) {
            BlockPos target = center.offset(offset.dx(), 0, offset.dz());
            if (!level.isInWorldBounds(target) || !level.isLoaded(target)) {
                continue;
            }
            if (player != null && (!level.mayInteract(player, target) || !player.mayUseItemAt(target, face, stack))) {
                continue;
            }

            BlockState targetState = level.getBlockState(target);
            DeicingLogic.MeltOutcome outcome = classifyMeltOutcome(targetState, level.dimensionType().ultraWarm());
            if (outcome == DeicingLogic.MeltOutcome.NONE) {
                continue;
            }

            if (outcome == DeicingLogic.MeltOutcome.TO_AIR) {
                level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            } else if (outcome == DeicingLogic.MeltOutcome.TO_WATER) {
                level.setBlock(target, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            }

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        ParticleTypes.SNOWFLAKE,
                        target.getX() + 0.5,
                        target.getY() + 0.3,
                        target.getZ() + 0.5,
                        3,
                        0.25,
                        0.15,
                        0.25,
                        0.01
                );
                if (protectionTicks > 0) {
                    DeicingProtectionTracker.markProtected(serverLevel.dimension().location().toString(), target, now, protectionTicks);
                }
            }
            meltedCount++;
        }

        if (meltedCount == 0) {
            return InteractionResult.PASS;
        }

        level.playSound(null, center, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.9F, 1.15F);
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    public static boolean isMeltableState(BlockState state) {
        return state.is(Blocks.SNOW)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.ICE)
                || state.is(Blocks.FROSTED_ICE);
    }

    public static DeicingLogic.MeltOutcome classifyMeltOutcome(BlockState state, boolean ultraWarm) {
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK)) {
            return DeicingLogic.determineOutcome(DeicingLogic.ColdBlockKind.SNOW, ultraWarm);
        }
        if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
            return DeicingLogic.determineOutcome(DeicingLogic.ColdBlockKind.ICE, ultraWarm);
        }
        return DeicingLogic.MeltOutcome.NONE;
    }
}
