package com.abrinsky.brineworks.block;

import com.abrinsky.brineworks.BrineworksConfig;
import com.abrinsky.brineworks.fluid.ModFluids;
import com.abrinsky.brineworks.hydrology.EvaporationLogic;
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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.Locale;

public class EvaporationPanBlockEntity extends BlockEntity {
    public static final int TANK_CAPACITY_MB = 1000;

    private boolean suppressStateSync;

    private final FluidTank saltwaterTank = new FluidTank(
            TANK_CAPACITY_MB,
            stack -> stack.getFluid().isSame(ModFluids.SALTWATER.get())
    ) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            syncBlockState();
        }
    };

    private final IFluidHandler insertOnlyFluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? saltwaterTank.getFluid() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? TANK_CAPACITY_MB : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && saltwaterTank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return saltwaterTank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private final ItemStackHandler saltSlot = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ModItems.SALT.get());
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (!suppressStateSync) {
                setChanged();
                syncBlockState();
            }
        }
    };

    private final IItemHandler extractOnlyHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? saltSlot.getStackInSlot(0) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? saltSlot.extractItem(0, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? saltSlot.getSlotLimit(0) : 0;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private double evaporationProgress;
    private int evaporatedSaltUnits;
    private double lastSunMultiplier;

    public EvaporationPanBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EVAPORATION_PAN.get(), pos, state);
    }

    public IFluidHandler getFluidHandler() {
        return insertOnlyFluidHandler;
    }

    public IItemHandler getOutputItemHandler() {
        return extractOnlyHandler;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EvaporationPanBlockEntity pan) {
        int fluidAmount = pan.saltwaterTank.getFluidAmount();
        if (fluidAmount <= 0) {
            if (pan.evaporationProgress > 0.0) {
                pan.evaporationProgress = 0.0;
                pan.setChanged();
            }
            return;
        }

        ItemStack existingSalt = pan.saltSlot.getStackInSlot(0);
        int saltPerBucket = BrineworksConfig.SERVER.saltPerEvaporationBucket.get();
        if (!existingSalt.isEmpty() && existingSalt.getCount() >= existingSalt.getMaxStackSize()) {
            return;
        }

        Biome biome = level.getBiome(pos).value();
        boolean canSeeSky = level.canSeeSky(pos.above());
        boolean isDay = level.isDay();
        boolean isRaining = level.isRainingAt(pos.above());

        double multiplier = EvaporationLogic.computeSunMultiplier(
                biome.getBaseTemperature(),
                biome.hasPrecipitation() ? 0.5F : 0.0F,
                canSeeSky,
                isDay,
                isRaining
        );
        pan.lastSunMultiplier = multiplier;
        if (multiplier <= 0.0) {
            return;
        }

        int baseTicks = BrineworksConfig.SERVER.evaporationBaseTicks.get();
        EvaporationLogic.StepResult result = EvaporationLogic.advance(
                fluidAmount,
                pan.evaporationProgress,
                pan.evaporatedSaltUnits,
                multiplier,
                baseTicks,
                saltPerBucket
        );

        boolean changed = Double.compare(pan.evaporationProgress, result.newProgress()) != 0
                || pan.evaporatedSaltUnits != result.newEvaporatedUnits()
                || result.fluidConsumedMb() > 0
                || result.saltProduced() > 0;

        pan.evaporationProgress = result.newProgress();
        pan.evaporatedSaltUnits = result.newEvaporatedUnits();
        if (result.fluidConsumedMb() > 0) {
            pan.saltwaterTank.drain(result.fluidConsumedMb(), IFluidHandler.FluidAction.EXECUTE);
        }
        if (result.saltProduced() > 0) {
            pan.saltSlot.insertItem(0, new ItemStack(ModItems.SALT.get(), result.saltProduced()), false);
        }
        if (changed) {
            pan.setChanged();
            pan.syncBlockState();
        }
    }

    public ItemInteractionResult handleItemUse(Player player, InteractionHand hand, ItemStack stack) {
        if (stack.is(ModItems.SALTWATER_BUCKET.get())) {
            int filled = saltwaterTank.fill(new FluidStack(ModFluids.SALTWATER.get(), 1000), IFluidHandler.FluidAction.SIMULATE);
            if (filled < 1000) {
                if (level != null && !level.isClientSide()) {
                    sendStatus(player);
                }
                return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide());
            }
            if (level != null && !level.isClientSide()) {
                saltwaterTank.fill(new FluidStack(ModFluids.SALTWATER.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
                ItemStack emptied = ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET));
                player.setItemInHand(hand, emptied);
                level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                syncBlockState();
            }
            return ItemInteractionResult.sidedSuccess(level != null && level.isClientSide());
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
            syncBlockState();
        }
        return true;
    }

    private void sendStatus(Player player) {
        int fluidMb = saltwaterTank.getFluidAmount();
        int saltCount = saltSlot.getStackInSlot(0).getCount();
        int pct = Math.min(100, (int) Math.round((evaporatedSaltUnits / (double) EvaporationLogic.BUCKET_MB) * 100.0));
        String multText = String.format(Locale.ROOT, "%.2fx", lastSunMultiplier);

        player.displayClientMessage(
                Component.translatable("message.brineworks.evaporation_pan_status", fluidMb, TANK_CAPACITY_MB, pct, multText, saltCount)
                        .withStyle(ChatFormatting.AQUA),
                true
        );
    }

    /**
     * Safely removes stored salt during block removal without writing blockstate back into the world.
     */
    public ItemStack extractAllSaltForDrop() {
        suppressStateSync = true;
        try {
            ItemStack copy = saltSlot.getStackInSlot(0).copy();
            saltSlot.setStackInSlot(0, ItemStack.EMPTY);
            return copy;
        } finally {
            suppressStateSync = false;
        }
    }

    private void syncBlockState() {
        if (level == null || level.isClientSide() || isRemoved() || suppressStateSync) {
            return;
        }
        BlockState current = level.getBlockState(worldPosition);
        if (!(current.getBlock() instanceof EvaporationPanBlock)) {
            return;
        }
        int fluidLevel = EvaporationLogic.computeVisualFluidLevel(saltwaterTank.getFluidAmount(), TANK_CAPACITY_MB);
        boolean hasSalt = !saltSlot.getStackInSlot(0).isEmpty();
        if (current.getValue(EvaporationPanBlock.FLUID_LEVEL) != fluidLevel
                || current.getValue(EvaporationPanBlock.HAS_SALT) != hasSalt) {
            level.setBlock(
                    worldPosition,
                    current.setValue(EvaporationPanBlock.FLUID_LEVEL, fluidLevel)
                            .setValue(EvaporationPanBlock.HAS_SALT, hasSalt),
                    Block.UPDATE_ALL
            );
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag tankTag = new CompoundTag();
        saltwaterTank.writeToNBT(registries, tankTag);
        tag.put("SaltwaterTank", tankTag);
        tag.put("SaltSlot", saltSlot.serializeNBT(registries));
        tag.putDouble("EvaporationProgress", evaporationProgress);
        tag.putInt("EvaporatedSaltUnits", evaporatedSaltUnits);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("SaltwaterTank")) {
            saltwaterTank.readFromNBT(registries, tag.getCompound("SaltwaterTank"));
        }
        if (tag.contains("SaltSlot")) {
            saltSlot.deserializeNBT(registries, tag.getCompound("SaltSlot"));
        }
        evaporationProgress = tag.getDouble("EvaporationProgress");
        evaporatedSaltUnits = tag.getInt("EvaporatedSaltUnits");
    }
}
