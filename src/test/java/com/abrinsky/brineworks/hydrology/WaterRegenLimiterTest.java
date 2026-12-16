package com.abrinsky.brineworks.hydrology;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterRegenLimiterTest {

    @Test
    void allowsInitialRegenThenEnforcesPerPositionCooldown() {
        WaterRegenLimiter limiter = new WaterRegenLimiter();
        String dim = "minecraft:overworld";
        long pos = 100L;
        long chunk = 1L;

        assertTrue(limiter.tryAllowRegen(dim, pos, chunk, 1000L, 60, 0));
        assertFalse(limiter.tryAllowRegen(dim, pos, chunk, 1010L, 60, 0));
        assertFalse(limiter.tryAllowRegen(dim, pos, chunk, 1059L, 60, 0));
        assertEquals(1L, limiter.getRemainingPosCooldown(dim, pos, 1059L, 60));

        assertTrue(limiter.tryAllowRegen(dim, pos, chunk, 1060L, 60, 0));
        assertEquals(60L, limiter.getRemainingPosCooldown(dim, pos, 1060L, 60));
    }

    @Test
    void twoByTwoWellSameTickNeighborChecksSucceedThenThrottleNextTick() {
        WaterRegenLimiter limiter = new WaterRegenLimiter();
        String dim = "minecraft:overworld";
        long chunk = 12L;
        long neighborA = 1001L;
        long neighborB = 1002L;

        // FlowingFluid.getNewLiquid fires CreateFluidSourceEvent for both horizontal neighbors on tick 500.
        assertTrue(limiter.tryAllowRegen(dim, neighborA, chunk, 500L, 60, 20));
        assertTrue(limiter.tryAllowRegen(dim, neighborB, chunk, 500L, 60, 20));

        // Immediate next tick within cooldown is throttled (high-RPM pump drains the 2x2 well).
        assertFalse(limiter.tryAllowRegen(dim, neighborA, chunk, 501L, 60, 20));
        assertFalse(limiter.tryAllowRegen(dim, neighborB, chunk, 501L, 60, 20));

        // After full 60-tick position cooldown, both neighbors can regenerate a source again on tick 560.
        assertTrue(limiter.tryAllowRegen(dim, neighborA, chunk, 560L, 60, 20));
        assertTrue(limiter.tryAllowRegen(dim, neighborB, chunk, 560L, 60, 20));
    }

    @Test
    void enforcesPerChunkTrickleCooldownAcrossDifferentPositions() {
        WaterRegenLimiter limiter = new WaterRegenLimiter();
        String dim = "minecraft:overworld";
        long chunk = 7L;

        assertTrue(limiter.tryAllowRegen(dim, 1L, chunk, 200L, 60, 20));
        assertFalse(limiter.tryAllowRegen(dim, 2L, chunk, 205L, 60, 20));
        assertEquals(15L, limiter.getRemainingChunkCooldown(dim, chunk, 205L, 20));

        // After chunk cooldown expires, a different position in the same chunk can regenerate.
        assertTrue(limiter.tryAllowRegen(dim, 2L, chunk, 220L, 60, 20));
        // First position is still on its own 60-tick position cooldown.
        assertFalse(limiter.tryAllowRegen(dim, 1L, chunk, 240L, 60, 20));
        // After 60 ticks from first regen (and 20 ticks from second), first position works again.
        assertTrue(limiter.tryAllowRegen(dim, 1L, chunk, 260L, 60, 20));
    }

    @Test
    void isolatesCooldownsAcrossDimensionsAndClearsCleanly() {
        WaterRegenLimiter limiter = new WaterRegenLimiter();

        assertTrue(limiter.tryAllowRegen("minecraft:overworld", 5L, 1L, 100L, 60, 20));
        assertTrue(limiter.tryAllowRegen("minecraft:the_nether", 5L, 1L, 100L, 60, 20));
        assertEquals(1, limiter.trackedPositionCount("minecraft:overworld"));

        limiter.clearDimension("minecraft:overworld");
        assertEquals(0, limiter.trackedPositionCount("minecraft:overworld"));
        assertTrue(limiter.tryAllowRegen("minecraft:overworld", 5L, 1L, 101L, 60, 20));
        assertFalse(limiter.tryAllowRegen("minecraft:the_nether", 5L, 1L, 101L, 60, 20));
    }

    @Test
    void prunesExpiredEntriesOnceThresholdIsExceeded() {
        WaterRegenLimiter limiter = new WaterRegenLimiter();
        String dim = "minecraft:overworld";

        for (long i = 0; i < 4096; i++) {
            assertTrue(limiter.tryAllowRegen(dim, i, i, 100L, 60, 20));
        }
        assertEquals(4096, limiter.trackedPositionCount(dim));

        // After the 60-tick cooldown has expired, adding the 4097th entry triggers pruning of all 4096 old entries.
        assertTrue(limiter.tryAllowRegen(dim, 9999L, 9999L, 200L, 60, 20));
        assertEquals(1, limiter.trackedPositionCount(dim));
    }
}
