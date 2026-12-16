package com.abrinsky.brineworks.item;

import com.abrinsky.brineworks.BrineworksMod;
import com.abrinsky.brineworks.block.ModBlocks;
import com.abrinsky.brineworks.fluid.ModFluids;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BrineworksMod.MOD_ID);

    public static final FoodProperties SALTED_BEEF_FOOD = new FoodProperties.Builder()
            .nutrition(8)
            .saturationModifier(0.95F)
            .build();

    public static final FoodProperties SALTED_PORK_FOOD = new FoodProperties.Builder()
            .nutrition(8)
            .saturationModifier(0.95F)
            .build();

    public static final FoodProperties SALTED_FISH_FOOD = new FoodProperties.Builder()
            .nutrition(6)
            .saturationModifier(0.90F)
            .build();

    public static final DeferredItem<Item> SALT = ITEMS.register(
            "salt",
            () -> new SaltItem(new Item.Properties())
    );

    public static final DeferredItem<Item> SALTED_BEEF = ITEMS.register(
            "salted_beef",
            () -> new Item(new Item.Properties().food(SALTED_BEEF_FOOD))
    );

    public static final DeferredItem<Item> SALTED_PORK = ITEMS.register(
            "salted_pork",
            () -> new Item(new Item.Properties().food(SALTED_PORK_FOOD))
    );

    public static final DeferredItem<Item> SALTED_FISH = ITEMS.register(
            "salted_fish",
            () -> new Item(new Item.Properties().food(SALTED_FISH_FOOD))
    );

    public static final DeferredItem<BucketItem> SALTWATER_BUCKET = ITEMS.register(
            "saltwater_bucket",
            () -> new SaltwaterBucketItem(
                    ModFluids.SALTWATER.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)
            )
    );

    public static final DeferredItem<BucketItem> DISTILLED_WATER_BUCKET = ITEMS.register(
            "distilled_water_bucket",
            () -> new BucketItem(
                    ModFluids.DISTILLED_WATER.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)
            )
    );

    public static final DeferredItem<BlockItem> SALT_BLOCK_ITEM = ITEMS.register(
            "salt_block",
            () -> new BlockItem(ModBlocks.SALT_BLOCK.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> EVAPORATION_PAN_ITEM = ITEMS.register(
            "evaporation_pan",
            () -> new BlockItem(ModBlocks.EVAPORATION_PAN.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> DESALINATION_STILL_ITEM = ITEMS.register(
            "desalination_still",
            () -> new BlockItem(ModBlocks.DESALINATION_STILL.get(), new Item.Properties())
    );

    private ModItems() {
    }
}
