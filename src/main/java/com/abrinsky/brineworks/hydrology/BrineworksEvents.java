package com.abrinsky.brineworks.hydrology;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.command.BrineworksCommand;
import com.abrinsky.brineworks.fluid.ModFluids;
import com.abrinsky.brineworks.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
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
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.CreateFluidSourceEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

public final class BrineworksEvents {
    public static final WaterRegenLimiter WATER_REGEN_LIMITER = new WaterRegenLimiter();

    private BrineworksEvents() {
    }

    public static void register(IEventBus forgeBus) {
        forgeBus.addListener(BrineworksEvents::onCreateFluidSource);
        forgeBus.addListener(BrineworksEvents::onRightClickItem);
        forgeBus.addListener(BrineworksEvents::onRegisterCommands);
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
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(face), face, stack)) {
            return;
        }

        BlockState state = level.getBlockState(pos);
        FluidState fluidState = state.getFluidState();
        if (!fluidState.is(Fluids.WATER) || !fluidState.isSource()) {
            return;
        }

        if (!SalineBiomeDetector.isSalineBiome(level.getBiome(pos))) {
            return;
        }

        if (!level.isClientSide()) {
            if (state.getBlock() instanceof BucketPickup pickup) {
                ItemStack picked = pickup.pickupBlock(player, level, pos, state);
                if (picked.isEmpty()) {
                    return;
                }
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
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
        BlockState state = level.getBlockState(pos);
        FluidState fluidState = state.getFluidState();
        if (!fluidState.is(ModFluids.SALTWATER.get()) && !fluidState.is(ModFluids.FLOWING_SALTWATER.get())) {
            return;
        }
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
            return;
        }

        if (!level.isClientSide()) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 11);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            }
            player.awardStat(Stats.ITEM_USED.get(Items.WATER_BUCKET));
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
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
