package com.abrinsky.brineworks.hydrology;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

import java.util.Locale;

/**
 * Classifies whether a biome yields coastal saltwater when bucketing vanilla water.
 */
public final class SalineBiomeDetector {
    private SalineBiomeDetector() {
    }

    public static boolean isSalineBiome(Holder<Biome> biomeHolder) {
        if (biomeHolder == null) {
            return false;
        }
        return isSalineBiome(biomeHolder.is(BiomeTags.IS_OCEAN), biomeHolder.is(BiomeTags.IS_BEACH));
    }

    public static boolean isSalineBiome(boolean isOceanTag, boolean isBeachTag) {
        return isOceanTag || isBeachTag;
    }

    /**
     * Pure-Java helper for biome ID classification in unit tests or fallback diagnostics.
     */
    public static boolean isSalineBiomeId(String biomeId) {
        if (biomeId == null || biomeId.isBlank()) {
            return false;
        }
        String lower = biomeId.toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        String path = colon >= 0 ? lower.substring(colon + 1) : lower;
        return path.contains("ocean") || path.contains("beach") || path.equals("stony_shore");
    }
}
