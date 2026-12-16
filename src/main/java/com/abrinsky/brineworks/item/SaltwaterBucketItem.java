package com.abrinsky.brineworks.item;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.hydrology.SalineBiomeDetector;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Bucket of coastal saltwater.
 * - Pouring into an ocean or beach biome merges cleanly back into vanilla water.
 * - Pouring on dry land or pits places a real brineworks:saltwater fluid block.
 * - Pouring in ultra-warm dimensions (Nether) vaporizes cleanly like vanilla water.
 * - Using in open air (not aiming at a block) lets the player sip it for a brief nausea/hunger warning.
 */
public class SaltwaterBucketItem extends BucketItem {
    public static final int DRINK_DURATION = 32;
    public static final int NAUSEA_TICKS = 140;
    public static final int HUNGER_TICKS = 180;

    public SaltwaterBucketItem(Fluid content, Properties properties) {
        super(content, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);

        if (hitResult.getType() == HitResult.Type.MISS) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }

        if (hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos clickedPos = hitResult.getBlockPos();
            Direction face = hitResult.getDirection();
            BlockPos placePos = clickedPos.relative(face);
            if (!level.isInWorldBounds(clickedPos) || !level.isLoaded(clickedPos)) {
                return InteractionResultHolder.fail(stack);
            }

            BlockState clickedState = level.getBlockState(clickedPos);
            BlockPos targetPos = clickedState.canBeReplaced() ? clickedPos : placePos;
            if (!level.isInWorldBounds(targetPos) || !level.isLoaded(targetPos)) {
                return InteractionResultHolder.fail(stack);
            }

            if (level.dimensionType().ultraWarm()) {
                if (!level.mayInteract(player, targetPos) || !player.mayUseItemAt(targetPos, face, stack)) {
                    return InteractionResultHolder.fail(stack);
                }
                if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound(null, targetPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F);
                    serverLevel.sendParticles(
                            ParticleTypes.LARGE_SMOKE,
                            targetPos.getX() + 0.5,
                            targetPos.getY() + 0.5,
                            targetPos.getZ() + 0.5,
                            8,
                            0.3,
                            0.3,
                            0.3,
                            0.01
                    );
                }
                player.awardStat(Stats.ITEM_USED.get(this));
                return InteractionResultHolder.sidedSuccess(getEmptySuccessItem(stack, player), level.isClientSide());
            }

            if (BrineworksConfig.SERVER.enableSaltwaterOceanMerge.get()
                    && level.mayInteract(player, targetPos)
                    && player.mayUseItemAt(targetPos, face, stack)
                    && SalineBiomeDetector.isSalineBiome(level.getBiome(targetPos))) {
                BlockState targetState = level.getBlockState(targetPos);
                if (targetState.isAir() || targetState.canBeReplaced() || targetState.is(Blocks.WATER)) {
                    if (!level.isClientSide()) {
                        if (!targetState.isAir() && !targetState.is(Blocks.WATER)) {
                            level.destroyBlock(targetPos, true);
                        }
                        level.setBlock(targetPos, Blocks.WATER.defaultBlockState(), 11);
                        if (player instanceof ServerPlayer serverPlayer) {
                            CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, targetPos, stack);
                        }
                    }
                    level.playSound(player, targetPos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.awardStat(Stats.ITEM_USED.get(this));
                    return InteractionResultHolder.sidedSuccess(getEmptySuccessItem(stack, player), level.isClientSide());
                }
            }
        }

        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, HUNGER_TICKS, 0));
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F, 0.9F);
            if (entity instanceof Player player) {
                player.displayClientMessage(
                        Component.translatable("message.brineworks.saltwater_drink_warning")
                                .withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
        }
        if (entity instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
            return getEmptySuccessItem(stack, player);
        }
        return new ItemStack(Items.BUCKET);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
