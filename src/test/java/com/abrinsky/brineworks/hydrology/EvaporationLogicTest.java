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
        int totalSalt = 0;

        for (int tick = 0; tick < 1200; tick++) {
            EvaporationLogic.StepResult res = EvaporationLogic.advance(fluid, progress, 1.0, 1200, 2);
            progress = res.newProgress();
            fluid -= res.fluidConsumedMb();
            totalSalt += res.saltProduced();
        }

        assertEquals(0, fluid);
        assertEquals(2, totalSalt);
        assertEquals(0.0, progress);
    }

    @Test
    void visualFluidLevelMapsCleanlyFromEmptyToFull() {
        assertEquals(0, EvaporationLogic.computeVisualFluidLevel(0, 1000));
        assertEquals(1, EvaporationLogic.computeVisualFluidLevel(250, 1000));
        assertEquals(2, EvaporationLogic.computeVisualFluidLevel(500, 1000));
        assertEquals(3, EvaporationLogic.computeVisualFluidLevel(1000, 1000));
    }
}
