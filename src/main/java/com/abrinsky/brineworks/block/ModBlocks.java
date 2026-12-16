package com.abrinsky.brineworks.block;

import com.abrinsky.brineworks.BrineworksMod;
import com.abrinsky.brineworks.fluid.ModFluids;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BrineworksMod.MOD_ID);

    public static final DeferredBlock<LiquidBlock> SALTWATER_BLOCK = BLOCKS.register(
            "saltwater",
            () -> new LiquidBlock(
                    ModFluids.SALTWATER.get(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                            .mapColor(MapColor.COLOR_CYAN)
            )
    );

    public static final DeferredBlock<LiquidBlock> DISTILLED_WATER_BLOCK = BLOCKS.register(
            "distilled_water",
            () -> new LiquidBlock(
                    ModFluids.DISTILLED_WATER.get(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                            .mapColor(MapColor.COLOR_LIGHT_BLUE)
            )
    );

    public static final DeferredBlock<Block> SALT_BLOCK = BLOCKS.register(
            "salt_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(1.5F, 3.0F)
                    .sound(SoundType.CALCITE)
                    .requiresCorrectToolForDrops())
    );

    public static final DeferredBlock<EvaporationPanBlock> EVAPORATION_PAN = BLOCKS.register(
            "evaporation_pan",
            () -> new EvaporationPanBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5F, 4.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .requiresCorrectToolForDrops())
    );

    public static final DeferredBlock<DesalinationStillBlock> DESALINATION_STILL = BLOCKS.register(
            "desalination_still",
            () -> new DesalinationStillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops())
    );

    private ModBlocks() {
    }
}
