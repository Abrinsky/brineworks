package com.abrinsky.brineworks.hydrology;

/**
 * Pure-Java solar evaporation math for the Solar Evaporation Pan.
 * Evaporates saltwater millibuckets continuously and only crystallizes Salt once
 * a full mass-conserving volume of brine (e.g. 500 mB per Salt at 2 Salt/bucket)
 * has actually evaporated, preventing sub-bucket fluid-trickle duplication.
 */
public final class EvaporationLogic {
    public static final int BUCKET_MB = 1000;
    public static final double MIN_SUN_MULTIPLIER = 0.25;
    public static final double MAX_SUN_MULTIPLIER = 2.50;

    private EvaporationLogic() {
    }

    /**
     * Computes the solar evaporation speed multiplier based on open sky, daytime, weather,
     * biome base temperature, and dryness (downfall).
     *
     * Returns 0.0 when sheltered, at night, or raining.
     */
    public static double computeSunMultiplier(
            float biomeTemperature,
            float biomeDownfall,
            boolean canSeeSky,
            boolean isDay,
            boolean isRaining
    ) {
        if (!canSeeSky || !isDay || isRaining) {
            return 0.0;
        }

        double tempFactor;
        if (biomeTemperature >= 1.5F) {
            tempFactor = 1.80;
        } else if (biomeTemperature >= 1.0F) {
            tempFactor = 1.45;
        } else if (biomeTemperature >= 0.7F) {
            tempFactor = 1.00;
        } else if (biomeTemperature >= 0.3F) {
            tempFactor = 0.75;
        } else {
            tempFactor = 0.50;
        }

        double drynessBonus = biomeDownfall <= 0.1F ? 0.40 : (biomeDownfall <= 0.4F ? 0.15 : 0.0);
        double total = tempFactor + drynessBonus;
        return Math.max(MIN_SUN_MULTIPLIER, Math.min(MAX_SUN_MULTIPLIER, total));
    }

    /**
     * Advances evaporation by one tick using mass-conserving millibucket accounting.
     * Each millibucket takes (baseTicksPerBucket / 1000.0) base ticks to evaporate.
     * Salt crystals are emitted only when accumulated evaporated mB reaches (1000 / saltPerBucket).
     */
    public static StepResult advance(
            int fluidAmountMb,
            double currentProgress,
            int currentEvaporatedMb,
            double sunMultiplier,
            int baseTicksPerBucket,
            int saltPerBucket
    ) {
        if (fluidAmountMb <= 0 || sunMultiplier <= 0.0 || baseTicksPerBucket <= 0 || saltPerBucket <= 0) {
            return new StepResult(currentProgress, currentEvaporatedMb, 0, 0);
        }

        double ticksPerMb = baseTicksPerBucket / (double) BUCKET_MB;
        double nextProgress = currentProgress + sunMultiplier;
        int mbReady = (int) Math.floor(nextProgress / ticksPerMb);
        if (mbReady <= 0) {
            return new StepResult(nextProgress, currentEvaporatedMb, 0, 0);
        }

        int consumedMb = Math.min(fluidAmountMb, mbReady);
        double remainingProgress = Math.max(0.0, nextProgress - (consumedMb * ticksPerMb));
        if (consumedMb == fluidAmountMb) {
            remainingProgress = 0.0;
        }

        int totalSaltUnits = currentEvaporatedMb + (consumedMb * saltPerBucket);
        int saltProduced = totalSaltUnits / BUCKET_MB;
        int nextEvaporatedUnits = totalSaltUnits % BUCKET_MB;

        return new StepResult(remainingProgress, nextEvaporatedUnits, consumedMb, saltProduced);
    }

    /**
     * Maps current fluid amount to visual blockstate level 0..3.
     */
    public static int computeVisualFluidLevel(int fluidAmountMb, int capacityMb) {
        if (fluidAmountMb <= 0 || capacityMb <= 0) {
            return 0;
        }
        double ratio = fluidAmountMb / (double) capacityMb;
        if (ratio <= 0.34) {
            return 1;
        }
        if (ratio <= 0.67) {
            return 2;
        }
        return 3;
    }

    public record StepResult(double newProgress, int newEvaporatedUnits, int fluidConsumedMb, int saltProduced) {
    }
}
