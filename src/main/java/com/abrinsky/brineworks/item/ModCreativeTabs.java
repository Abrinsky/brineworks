package com.abrinsky.brineworks.item;

import com.abrinsky.brineworks.BrineworksMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BrineworksMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BRINEWORKS_TAB = CREATIVE_TABS.register(
            "brineworks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.brineworks"))
                    .icon(() -> new ItemStack(ModItems.SALT.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.SALTWATER_BUCKET.get());
                        output.accept(ModItems.DISTILLED_WATER_BUCKET.get());
                        output.accept(ModItems.EVAPORATION_PAN_ITEM.get());
                        output.accept(ModItems.DESALINATION_STILL_ITEM.get());
                        output.accept(ModItems.SALT.get());
                        output.accept(ModItems.SALT_BLOCK_ITEM.get());
                        output.accept(ModItems.SALTED_BEEF.get());
                        output.accept(ModItems.SALTED_PORK.get());
                        output.accept(ModItems.SALTED_FISH.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }
}
