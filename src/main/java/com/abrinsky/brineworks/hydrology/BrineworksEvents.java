package com.abrinsky.brineworks.hydrology;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.command.BrineworksCommand;
import com.abrinsky.brineworks.fluid.ModFluids;
import com.abrinsky.brineworks.item.ModItems;
import com.abrinsky.brineworks.item.SaltItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.CreateFluidSourceEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.List;

public final class BrineworksEvents {
    public static final WaterRegenLimiter WATER_REGEN_LIMITER = new WaterRegenLimiter();
    private static final int DEICING_CHECK_INTERVAL_TICKS = 40;

    private BrineworksEvents() {
    }

    public static void register(IEventBus forgeBus) {
        forgeBus.addListener(BrineworksEvents::onCreateFluidSource);
        forgeBus.addListener(BrineworksEvents::onRightClickItem);
        forgeBus.addListener(BrineworksEvents::onRegisterCommands);
        forgeBus.addListener(BrineworksEvents::onLevelTick);
        forgeBus.addListener(BrineworksEvents::onChunkUnload);
        forgeBus.addListener(BrineworksEvents::onLevelUnload);
        forgeBus.addListener(BrineworksEvents::onServerStopping);
    }

    private static void onCreateFluidSource(CreateFluidSourceEvent event) {
        if (!BrineworksConfig.SERVER.enableRateLimitedWaterSources.get()) {
            return;
        }
        if (!event.canConvert()) {
            return;
        }
        FluidState fluidState = event.getState().getFluidState();
        if (!fluidState.is(Fluids.WATER) && !fluidState.is(Fluids.FLOWING_WATER)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos pos = event.getPos();
        String dimKey = serverLevel.dimension().location().toString();
        long chunkKey = ChunkPos.asLong(pos);
        long nowTick = serverLevel.getGameTime();
        int posCooldown = BrineworksConfig.SERVER.waterSourceRegenCooldownTicks.get();
        int chunkCooldown = BrineworksConfig.SERVER.waterSourceChunkCooldownTicks.get();

        boolean allowed = WATER_REGEN_LIMITER.tryAllowRegen(
                dimKey,
                pos.asLong(),
                chunkKey,
                nowTick,
                posCooldown,
                chunkCooldown
        );
        if (!allowed) {
            event.setCanConvert(false);
            long remPos = WATER_REGEN_LIMITER.getRemainingPosCooldown(dimKey, pos.asLong(), nowTick, posCooldown);
            long remChunk = WATER_REGEN_LIMITER.getRemainingChunkCooldown(dimKey, chunkKey, nowTick, chunkCooldown);
            int delay = (int) Math.max(5L, Math.min(200L, Math.max(remPos, remChunk)));
            serverLevel.scheduleTick(pos, fluidState.getType(), delay);
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        ItemStack stack = event.getItemStack();
        InteractionHand hand = event.getHand();

        if (stack.is(Items.BUCKET) && BrineworksConfig.SERVER.enableOceanSaltwaterExtraction.get()) {
            handleOceanSaltwaterExtraction(event, level, player, hand, stack);
            return;
        }

        if (stack.is(Items.WATER_BUCKET)) {
            handleFreshwaterIntoSaltwaterPit(event, level, player, hand, stack);
        }
    }

    private static void handleOceanSaltwaterExtraction(
            PlayerInteractEvent.RightClickItem event,
            Level level,
            Player player,
            InteractionHand hand,
            ItemStack stack
    ) {
        BlockHitResult hit = raycastFluid(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return;
        }
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(face), face, stack)) {
            return;
        }

        BlockState state = level.getBlockState(pos);
        FluidState fluidState = state.getFluidState();
        if (!fluidState.is(Fluids.WATER) || !fluidState.isSource()) {
            return;
        }
        // Match vanilla BucketItem: only pick up from BucketPickup blocks (Water / SimpleWaterloggedBlock),
        // never destroying kelp, seagrass, or bubble columns.
        if (!(state.getBlock() instanceof BucketPickup pickup)) {
            return;
        }

        if (!SalineBiomeDetector.isSalineBiome(level.getBiome(pos))) {
            return;
        }

        if (!level.isClientSide()) {
            ItemStack picked = pickup.pickupBlock(player, level, pos, state);
            if (picked.isEmpty()) {
                return;
            }
            ItemStack result = ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.SALTWATER_BUCKET.get()));
            player.setItemInHand(hand, result);
            player.awardStat(Stats.ITEM_USED.get(Items.BUCKET));
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
    }

    private static void handleFreshwaterIntoSaltwaterPit(
            PlayerInteractEvent.RightClickItem event,
            Level level,
            Player player,
            InteractionHand hand,
            ItemStack stack
    ) {
        BlockHitResult hit = raycastFluid(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return;
        }

        BlockState state = level.getBlockState(pos);
        FluidState fluidState = state.getFluidState();
        if (!fluidState.is(ModFluids.SALTWATER.get()) && !fluidState.is(ModFluids.FLOWING_SALTWATER.get())) {
            return;
        }
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
            return;
        }

        if (!level.isClientSide()) {
            if (level.dimensionType().ultraWarm()) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(
                            ParticleTypes.LARGE_SMOKE,
                            pos.getX() + 0.5,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5,
                            8,
                            0.3,
                            0.3,
                            0.3,
                            0.01
                    );
                }
            } else {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 11);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            ItemStack emptied = BucketItem.getEmptySuccessItem(stack, player);
            player.setItemInHand(hand, emptied);
            player.awardStat(Stats.ITEM_USED.get(Items.WATER_BUCKET));
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        long nowTick = serverLevel.getGameTime();
        if (nowTick % DEICING_CHECK_INTERVAL_TICKS != 0L) {
            return;
        }
        String dimKey = serverLevel.dimension().location().toString();
        List<Long> protectedPositions = DeicingProtectionTracker.getActiveProtectedPositions(dimKey, nowTick);
        if (protectedPositions.isEmpty()) {
            return;
        }

        boolean ultraWarm = serverLevel.dimensionType().ultraWarm();
        for (long posKey : protectedPositions) {
            BlockPos pos = BlockPos.of(posKey);
            if (!serverLevel.isInWorldBounds(pos) || !serverLevel.isLoaded(pos)) {
                continue;
            }
            BlockState state = serverLevel.getBlockState(pos);
            DeicingLogic.MeltOutcome outcome = SaltItem.classifyMeltOutcome(state, ultraWarm);
            if (outcome == DeicingLogic.MeltOutcome.TO_AIR) {
                serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            } else if (outcome == DeicingLogic.MeltOutcome.TO_WATER) {
                serverLevel.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private static BlockHitResult raycastFluid(Level level, Player player, ClipContext.Fluid fluidMode) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = player.blockInteractionRange();
        Vec3 end = eyePos.add(look.scale(reach));
        return level.clip(new ClipContext(eyePos, end, ClipContext.Block.OUTLINE, fluidMode, player));
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        BrineworksCommand.register(event.getDispatcher());
    }

    private static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            String dimKey = serverLevel.dimension().location().toString();
            WATER_REGEN_LIMITER.clearChunk(dimKey, event.getChunk().getPos().toLong());
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            String dimKey = serverLevel.dimension().location().toString();
            WATER_REGEN_LIMITER.clearDimension(dimKey);
            DeicingProtectionTracker.clearDimension(dimKey);
        }
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        WATER_REGEN_LIMITER.clearAll();
        DeicingProtectionTracker.clearAll();
    }
}
