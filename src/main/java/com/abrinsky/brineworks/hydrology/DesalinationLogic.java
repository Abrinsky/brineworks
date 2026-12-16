package com.abrinsky.brineworks.hydrology;

/**
 * Pure-Java desalination still processing math.
 */
public final class DesalinationLogic {
    public static final int HEAT_NONE = 0;
    public static final int HEAT_NORMAL = 1;
    public static final int HEAT_SUPERHEATED = 2;

    public static final int BATCH_MB = 250;
    public static final int BUCKET_MB = 1000;

    private DesalinationLogic() {
    }

    /**
     * Advances the desalination still by one server tick.
     * Each completed 250 mB batch converts 250 mB saltwater into 250 mB distilled water
     * and accumulates salt byproduct proportional to saltPerBucket.
     */
    public static StepResult step(
            int heatLevel,
            int inputFluidMb,
            int outputFluidMb,
            int outputCapacityMb,
            int saltSlotRoom,
            int currentProgress,
            int currentSaltRemainderMb,
            int ticksPerBatch,
            int saltPerBucket
    ) {
        boolean hasHeat = heatLevel > HEAT_NONE;
        boolean hasInput = inputFluidMb >= BATCH_MB;
        boolean hasOutputRoom = (outputCapacityMb - outputFluidMb) >= BATCH_MB;
        boolean hasSaltRoom = saltSlotRoom > 0;

        if (!hasHeat || !hasInput || !hasOutputRoom || !hasSaltRoom || ticksPerBatch <= 0) {
            int cooledProgress = Math.max(0, currentProgress - 1);
            return new StepResult(false, cooledProgress, currentSaltRemainderMb, 0, 0, 0);
        }

        int nextProgress = currentProgress + heatLevel;
        if (nextProgress < ticksPerBatch) {
            return new StepResult(true, nextProgress, currentSaltRemainderMb, 0, 0, 0);
        }

        int leftoverProgress = nextProgress - ticksPerBatch;
        int totalSaltUnits = currentSaltRemainderMb + (BATCH_MB * Math.max(0, saltPerBucket));
        int saltProduced = Math.min(saltSlotRoom, totalSaltUnits / BUCKET_MB);
        int nextSaltRemainder = totalSaltUnits - (saltProduced * BUCKET_MB);

        return new StepResult(
                true,
                leftoverProgress,
                nextSaltRemainder,
                BATCH_MB,
                BATCH_MB,
                saltProduced
        );
    }

    public record StepResult(
            boolean active,
            int newProgress,
            int newSaltRemainderMb,
            int saltwaterConsumedMb,
            int distilledProducedMb,
            int saltProduced
    ) {
    }
}
