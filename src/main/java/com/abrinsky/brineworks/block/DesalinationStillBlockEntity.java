package com.abrinsky.brineworks.block;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.fluid.ModFluids;
import com.abrinsky.brineworks.hydrology.DesalinationLogic;
import com.abrinsky.brineworks.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class DesalinationStillBlockEntity extends BlockEntity {
    public static final int TANK_CAPACITY_MB = 4000;

    private final FluidTank inputTank = new FluidTank(
            TANK_CAPACITY_MB,
            stack -> stack.getFluid().isSame(ModFluids.SALTWATER.get())
    ) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final FluidTank outputTank = new FluidTank(
            TANK_CAPACITY_MB,
            stack -> stack.getFluid().isSame(ModFluids.DISTILLED_WATER.get())
    ) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final IFluidHandler combinedFluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank == 0) {
                return inputTank.getFluid();
            }
            if (tank == 1) {
                return outputTank.getFluid();
            }
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return (tank == 0 || tank == 1) ? TANK_CAPACITY_MB : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            if (tank == 0) {
                return inputTank.isFluidValid(stack);
            }
            if (tank == 1) {
                return outputTank.isFluidValid(stack);
            }
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return inputTank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return outputTank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drain(maxDrain, action);
        }
    };

    private final ItemStackHandler saltSlot = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ModItems.SALT.get());
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler extractOnlySaltHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return saltSlot.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return saltSlot.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return saltSlot.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private int boilProgress;
    private int saltRemainderMb;

    public DesalinationStillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DESALINATION_STILL.get(), pos, state);
    }

    public IFluidHandler getFluidHandler() {
        return combinedFluidHandler;
    }

    public IItemHandler getOutputItemHandler() {
        return extractOnlySaltHandler;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DesalinationStillBlockEntity still) {
        int heatLevel = detectHeatLevel(level.getBlockState(pos.below()));
        int ticksPerBatch = BrineworksConfig.SERVER.desalinationTicksPerBatch.get();
        int saltPerBucket = BrineworksConfig.SERVER.desalinationSaltPerBucket.get();
        ItemStack existingSalt = still.saltSlot.getStackInSlot(0);
        int saltRoom = existingSalt.isEmpty() ? 64 : (existingSalt.getMaxStackSize() - existingSalt.getCount());

        DesalinationLogic.StepResult result = DesalinationLogic.step(
                heatLevel,
                still.inputTank.getFluidAmount(),
                still.outputTank.getFluidAmount(),
                TANK_CAPACITY_MB,
                saltRoom,
                still.boilProgress,
                still.saltRemainderMb,
                ticksPerBatch,
                saltPerBucket
        );

        boolean stateChanged = still.boilProgress != result.newProgress()
                || still.saltRemainderMb != result.newSaltRemainderMb()
                || result.saltwaterConsumedMb() > 0
                || result.distilledProducedMb() > 0
                || result.saltProduced() > 0;

        still.boilProgress = result.newProgress();
        still.saltRemainderMb = result.newSaltRemainderMb();

        if (result.saltwaterConsumedMb() > 0) {
            still.inputTank.drain(result.saltwaterConsumedMb(), IFluidHandler.FluidAction.EXECUTE);
        }
        if (result.distilledProducedMb() > 0) {
            still.outputTank.fill(new FluidStack(ModFluids.DISTILLED_WATER.get(), result.distilledProducedMb()), IFluidHandler.FluidAction.EXECUTE);
        }
        if (result.saltProduced() > 0) {
            still.saltSlot.insertItem(0, new ItemStack(ModItems.SALT.get(), result.saltProduced()), false);
        }

        boolean shouldBeActive = result.active();
        if (state.getBlock() instanceof DesalinationStillBlock && state.getValue(DesalinationStillBlock.ACTIVE) != shouldBeActive) {
            level.setBlock(pos, state.setValue(DesalinationStillBlock.ACTIVE, shouldBeActive), Block.UPDATE_ALL);
            stateChanged = true;
        }
        if (stateChanged) {
            still.setChanged();
        }
    }

    public static int detectHeatLevel(BlockState below) {
        if (below.is(Blocks.LAVA) || below.is(Blocks.SOUL_FIRE)) {
            return DesalinationLogic.HEAT_SUPERHEATED;
        }
        if (below.is(Blocks.SOUL_CAMPFIRE) && below.hasProperty(CampfireBlock.LIT) && below.getValue(CampfireBlock.LIT)) {
            return DesalinationLogic.HEAT_SUPERHEATED;
        }
        if (below.is(Blocks.CAMPFIRE) && below.hasProperty(CampfireBlock.LIT) && below.getValue(CampfireBlock.LIT)) {
            return DesalinationLogic.HEAT_NORMAL;
        }
        if (below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.FIRE)) {
            return DesalinationLogic.HEAT_NORMAL;
        }
        if (below.getBlock() instanceof AbstractFurnaceBlock
                && below.hasProperty(AbstractFurnaceBlock.LIT)
                && below.getValue(AbstractFurnaceBlock.LIT)) {
            return DesalinationLogic.HEAT_NORMAL;
        }
        return DesalinationLogic.HEAT_NONE;
    }

    public ItemInteractionResult handleItemUse(Player player, InteractionHand hand, ItemStack stack) {
        if (stack.is(ModItems.SALTWATER_BUCKET.get())) {
            int filled = inputTank.fill(new FluidStack(ModFluids.SALTWATER.get(), 1000), IFluidHandler.FluidAction.SIMULATE);
            if (filled < 1000) {
                if (level != null && !level.isClientSide()) {
                    sendStatus(player);
                }
                return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide());
            }
            if (level != null && !level.isClientSide()) {
                inputTank.fill(new FluidStack(ModFluids.SALTWATER.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
                ItemStack emptied = ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET));
                player.setItemInHand(hand, emptied);
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide());
        }

        if (stack.is(Items.BUCKET)) {
            FluidStack drained = outputTank.drain(1000, IFluidHandler.FluidAction.SIMULATE);
            if (drained.getAmount() >= 1000) {
                if (level != null && !level.isClientSide()) {
                    outputTank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                    ItemStack filledBucket = ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.DISTILLED_WATER_BUCKET.get()));
                    player.setItemInHand(hand, filledBucket);
                    level.playSound(null, worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.05F);
                }
                return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide());
            }
        }

        if (tryHarvestSalt(player)) {
            return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide());
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public InteractionResult handleEmptyHandUse(Player player) {
        if (tryHarvestSalt(player)) {
            return InteractionResult.sidedSuccess(level != null && level.isClientSide());
        }
        if (level != null && !level.isClientSide()) {
            sendStatus(player);
        }
        return InteractionResult.sidedSuccess(level != null && level.isClientSide());
    }

    private boolean tryHarvestSalt(Player player) {
        ItemStack stored = saltSlot.getStackInSlot(0);
        if (stored.isEmpty()) {
            return false;
        }
        if (level != null && !level.isClientSide()) {
            ItemStack extracted = saltSlot.extractItem(0, stored.getCount(), false);
            if (!player.getInventory().add(extracted)) {
                player.drop(extracted, false);
            }
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.7F, 1.35F);
        }
        return true;
    }

    private void sendStatus(Player player) {
        int heatLevel = level != null ? detectHeatLevel(level.getBlockState(worldPosition.below())) : 0;
        String heatLabel = heatLevel >= DesalinationLogic.HEAT_SUPERHEATED ? "Superheated"
                : (heatLevel > 0 ? "Heated" : "Cold");
        int saltCount = saltSlot.getStackInSlot(0).getCount();
        player.displayClientMessage(
                Component.translatable(
                        "message.brineworks.desalination_still_status",
                        heatLabel,
                        inputTank.getFluidAmount(),
                        TANK_CAPACITY_MB,
                        outputTank.getFluidAmount(),
                        TANK_CAPACITY_MB,
                        saltCount
                ).withStyle(heatLevel > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY),
                true
        );
    }

    public ItemStack extractAllSaltForDrop() {
        return saltSlot.extractItem(0, 64, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag inTag = new CompoundTag();
        inputTank.writeToNBT(registries, inTag);
        tag.put("InputTank", inTag);

        CompoundTag outTag = new CompoundTag();
        outputTank.writeToNBT(registries, outTag);
        tag.put("OutputTank", outTag);

        tag.put("SaltSlot", saltSlot.serializeNBT(registries));
        tag.putInt("BoilProgress", boilProgress);
        tag.putInt("SaltRemainderMb", saltRemainderMb);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("InputTank")) {
            inputTank.readFromNBT(registries, tag.getCompound("InputTank"));
        }
        if (tag.contains("OutputTank")) {
            outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        }
        if (tag.contains("SaltSlot")) {
            saltSlot.deserializeNBT(registries, tag.getCompound("SaltSlot"));
        }
        boilProgress = tag.getInt("BoilProgress");
        saltRemainderMb = tag.getInt("SaltRemainderMb");
    }
}
