package com.abrinsky.brineworks.fluid;

import com.abrinsky.brineworks.BrineworksMod;
import com.abrinsky.brineworks.block.ModBlocks;
import com.abrinsky.brineworks.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, BrineworksMod.MOD_ID);

    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, BrineworksMod.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> SALTWATER_TYPE = FLUID_TYPES.register(
            "saltwater",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid.brineworks.saltwater")
                    .density(1025)
                    .viscosity(1050)
                    .temperature(295)
                    .canSwim(true)
                    .canDrown(true)
                    .canExtinguish(true)
                    .supportsBoating(true)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH))
    );

    public static final DeferredHolder<FluidType, FluidType> DISTILLED_WATER_TYPE = FLUID_TYPES.register(
            "distilled_water",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid.brineworks.distilled_water")
                    .density(1000)
                    .viscosity(950)
                    .temperature(298)
                    .canSwim(true)
                    .canDrown(true)
                    .canExtinguish(true)
                    .supportsBoating(true)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH))
    );

    public static final DeferredHolder<Fluid, FlowingFluid> SALTWATER = FLUIDS.register(
            "saltwater",
            () -> new BaseFlowingFluid.Source(saltwaterProperties())
    );

    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_SALTWATER = FLUIDS.register(
            "flowing_saltwater",
            () -> new BaseFlowingFluid.Flowing(saltwaterProperties())
    );

    public static final DeferredHolder<Fluid, FlowingFluid> DISTILLED_WATER = FLUIDS.register(
            "distilled_water",
            () -> new BaseFlowingFluid.Source(distilledWaterProperties())
    );

    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_DISTILLED_WATER = FLUIDS.register(
            "flowing_distilled_water",
            () -> new BaseFlowingFluid.Flowing(distilledWaterProperties())
    );

    private static BaseFlowingFluid.Properties saltwaterProperties() {
        return new BaseFlowingFluid.Properties(SALTWATER_TYPE, SALTWATER, FLOWING_SALTWATER)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .block(ModBlocks.SALTWATER_BLOCK)
                .bucket(ModItems.SALTWATER_BUCKET);
    }

    private static BaseFlowingFluid.Properties distilledWaterProperties() {
        return new BaseFlowingFluid.Properties(DISTILLED_WATER_TYPE, DISTILLED_WATER, FLOWING_DISTILLED_WATER)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .block(ModBlocks.DISTILLED_WATER_BLOCK)
                .bucket(ModItems.DISTILLED_WATER_BUCKET);
    }

    private ModFluids() {
    }
}
