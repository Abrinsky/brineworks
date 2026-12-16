package com.abrinsky.brineworks.block;

import com.abrinsky.brineworks.BrineworksMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BrineworksMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EvaporationPanBlockEntity>> EVAPORATION_PAN =
            BLOCK_ENTITIES.register(
                    "evaporation_pan",
                    () -> BlockEntityType.Builder.of(
                            EvaporationPanBlockEntity::new,
                            ModBlocks.EVAPORATION_PAN.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DesalinationStillBlockEntity>> DESALINATION_STILL =
            BLOCK_ENTITIES.register(
                    "desalination_still",
                    () -> BlockEntityType.Builder.of(
                            DesalinationStillBlockEntity::new,
                            ModBlocks.DESALINATION_STILL.get()
                    ).build(null)
            );

    private ModBlockEntities() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                EVAPORATION_PAN.get(),
                (be, side) -> be.getFluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                EVAPORATION_PAN.get(),
                (be, side) -> be.getOutputItemHandler()
        );

        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                DESALINATION_STILL.get(),
                (be, side) -> be.getFluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                DESALINATION_STILL.get(),
                (be, side) -> be.getOutputItemHandler()
        );
    }
}
