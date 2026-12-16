package com.abrinsky.brineworks.hydrology;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaporationLogicTest {

    @Test
    void pausesWhenShelteredAtNightOrRaining() {
        assertEquals(0.0, EvaporationLogic.computeSunMultiplier(2.0F, 0.0F, false, true, false));
        assertEquals(0.0, EvaporationLogic.computeSunMultiplier(2.0F, 0.0F, true, false, false));
        assertEquals(0.0, EvaporationLogic.computeSunMultiplier(2.0F, 0.0F, true, true, true));
    }

    @Test
    void warmDryBiomesEvaporateFasterThanTemperateOrColdBiomes() {
        double desert = EvaporationLogic.computeSunMultiplier(2.0F, 0.0F, true, true, false);
        double plains = EvaporationLogic.computeSunMultiplier(0.8F, 0.4F, true, true, false);
        double taiga = EvaporationLogic.computeSunMultiplier(0.25F, 0.8F, true, true, false);

        assertTrue(desert > plains, "Desert multiplier should exceed plains");
        assertTrue(plains > taiga, "Plains multiplier should exceed cold taiga");
        assertTrue(desert <= EvaporationLogic.MAX_SUN_MULTIPLIER);
        assertTrue(taiga >= EvaporationLogic.MIN_SUN_MULTIPLIER);
    }

    @Test
    void advancesAndCrystallizesFullBucketOfSaltwater() {
        int fluid = 1000;
        double progress = 0.0;
        int evaporatedUnits = 0;
        int totalSalt = 0;

        for (int tick = 0; tick < 1200; tick++) {
            EvaporationLogic.StepResult res = EvaporationLogic.advance(fluid, progress, evaporatedUnits, 1.0, 1200, 2);
            progress = res.newProgress();
            evaporatedUnits = res.newEvaporatedUnits();
            fluid -= res.fluidConsumedMb();
            totalSalt += res.saltProduced();
        }

        assertEquals(0, fluid);
        assertEquals(2, totalSalt);
        assertEquals(0, evaporatedUnits);
        assertEquals(0.0, progress);
    }

    @Test
    void tricklingOneMillibucketAtATimeNeverDuplicatesSalt() {
        double progress = 0.0;
        int evaporatedUnits = 0;
        int totalSalt = 0;

        // Simulate a pipe trickling 1 mB of saltwater into the pan 1000 separate times.
        for (int trickle = 0; trickle < 1000; trickle++) {
            int fluid = 1;
            while (fluid > 0) {
                EvaporationLogic.StepResult res = EvaporationLogic.advance(fluid, progress, evaporatedUnits, 1.0, 1200, 2);
                progress = res.newProgress();
                evaporatedUnits = res.newEvaporatedUnits();
                fluid -= res.fluidConsumedMb();
                totalSalt += res.saltProduced();
            }
        }

        assertEquals(2, totalSalt, "1000 trickled 1 mB drops must produce exactly 2 Salt, not 1000");
        assertEquals(0, evaporatedUnits);
    }

    @Test
    void visualFluidLevelMapsCleanlyFromEmptyToFull() {
        assertEquals(0, EvaporationLogic.computeVisualFluidLevel(0, 1000));
        assertEquals(1, EvaporationLogic.computeVisualFluidLevel(250, 1000));
        assertEquals(2, EvaporationLogic.computeVisualFluidLevel(500, 1000));
        assertEquals(3, EvaporationLogic.computeVisualFluidLevel(1000, 1000));
    }
}
