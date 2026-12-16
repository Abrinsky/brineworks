package com.abrinsky.brineworks;

import com.abrinsky.brineworks.block.ModBlockEntities;
import com.abrinsky.brineworks.block.ModBlocks;
import com.abrinsky.brineworks.client.BrineworksClient;
import com.abrinsky.brineworks.fluid.ModFluids;
import com.abrinsky.brineworks.hydrology.BrineworksEvents;
import com.abrinsky.brineworks.item.ModCreativeTabs;
import com.abrinsky.brineworks.item.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(BrineworksMod.MOD_ID)
public final class BrineworksMod {
    public static final String MOD_ID = "brineworks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public BrineworksMod(IEventBus modEventBus, ModContainer modContainer) {
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.SERVER, BrineworksConfig.SERVER_SPEC);

        modEventBus.addListener(ModBlockEntities::registerCapabilities);
        BrineworksEvents.register(NeoForge.EVENT_BUS);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            BrineworksClient.init(modEventBus, modContainer);
        }
    }
}
