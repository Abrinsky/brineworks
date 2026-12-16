package com.abrinsky.brineworks;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class BrineworksConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final Server SERVER;

    static {
        ModConfigSpec.Builder serverBuilder = new ModConfigSpec.Builder();
        SERVER = new Server(serverBuilder);
        SERVER_SPEC = serverBuilder.build();
    }

    private BrineworksConfig() {
    }

    public static final class Server {
        public final ModConfigSpec.BooleanValue enableRateLimitedWaterSources;
        public final ModConfigSpec.IntValue waterSourceRegenCooldownTicks;
        public final ModConfigSpec.IntValue waterSourceChunkCooldownTicks;

        public final ModConfigSpec.BooleanValue enableOceanSaltwaterExtraction;
        public final ModConfigSpec.BooleanValue enableSaltwaterOceanMerge;

        public final ModConfigSpec.IntValue evaporationBaseTicks;
        public final ModConfigSpec.IntValue saltPerEvaporationBucket;

        public final ModConfigSpec.IntValue desalinationTicksPerBatch;
        public final ModConfigSpec.IntValue desalinationSaltPerBucket;

        public final ModConfigSpec.BooleanValue enableSaltDeicing;
        public final ModConfigSpec.IntValue deicingRadius;
        public final ModConfigSpec.IntValue deicingProtectionTicks;

        Server(ModConfigSpec.Builder builder) {
            builder.push("hydrology");
            enableRateLimitedWaterSources = builder
                    .comment("Rate-limit infinite vanilla water source regeneration so slow hand-bucketing works normally while rapid industrial pumping drains small puddles.")
                    .define("enableRateLimitedWaterSources", true);
            waterSourceRegenCooldownTicks = builder
                    .comment("Minimum ticks between water source regenerations at the same block position (60 = 3 seconds).")
                    .defineInRange("waterSourceRegenCooldownTicks", 60, 1, 2400);
            waterSourceChunkCooldownTicks = builder
                    .comment("Minimum ticks between water source regenerations within the same chunk (20 = 1 second, 0 disables chunk-wide throttling).")
                    .defineInRange("waterSourceChunkCooldownTicks", 20, 0, 1200);
            enableOceanSaltwaterExtraction = builder
                    .comment("Filling an empty bucket from water inside ocean or beach biomes extracts a Saltwater Bucket instead of fresh water.")
                    .define("enableOceanSaltwaterExtraction", true);
            enableSaltwaterOceanMerge = builder
                    .comment("Pouring a Saltwater Bucket back into an ocean or beach biome cleanly merges into vanilla water.")
                    .define("enableSaltwaterOceanMerge", true);
            builder.pop();

            builder.push("processing");
            evaporationBaseTicks = builder
                    .comment("Base ticks required for a Solar Evaporation Pan to evaporate 1000 mB of saltwater at 1.0x sun multiplier (1200 = 60 seconds).")
                    .defineInRange("evaporationBaseTicks", 1200, 100, 24000);
            saltPerEvaporationBucket = builder
                    .comment("Salt items produced per 1000 mB of saltwater evaporated in a Solar Evaporation Pan.")
                    .defineInRange("saltPerEvaporationBucket", 2, 1, 16);
            desalinationTicksPerBatch = builder
                    .comment("Base ticks for a Copper Desalination Still to boil one 250 mB saltwater batch at normal heat (100 = 5 seconds).")
                    .defineInRange("desalinationTicksPerBatch", 100, 10, 2400);
            desalinationSaltPerBucket = builder
                    .comment("Salt byproduct items produced per 1000 mB of saltwater distilled in a Copper Desalination Still.")
                    .defineInRange("desalinationSaltPerBucket", 2, 1, 16);
            builder.pop();

            builder.push("salt");
            enableSaltDeicing = builder
                    .comment("Allow right-clicking Salt onto snow or ice to melt a patch cleanly.")
                    .define("enableSaltDeicing", true);
            deicingRadius = builder
                    .comment("Horizontal radius in blocks melted when applying Salt to snow or ice (1 = 3x3 patch).")
                    .defineInRange("deicingRadius", 1, 0, 3);
            deicingProtectionTicks = builder
                    .comment("Ticks that a de-iced block resists refreezing (6000 = 5 minutes).")
                    .defineInRange("deicingProtectionTicks", 6000, 0, 72000);
            builder.pop();
        }
    }
}
