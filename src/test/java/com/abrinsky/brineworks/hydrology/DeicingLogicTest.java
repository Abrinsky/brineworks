package com.abrinsky.brineworks.hydrology;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeicingLogicTest {

    @Test
    void computesCleanThreeByThreePatchForRadiusOne() {
        List<DeicingLogic.Offset> patch = DeicingLogic.computePatchOffsets(1);
        assertEquals(9, patch.size());
        assertTrue(patch.contains(new DeicingLogic.Offset(-1, -1)));
        assertTrue(patch.contains(new DeicingLogic.Offset(0, 0)));
        assertTrue(patch.contains(new DeicingLogic.Offset(1, 1)));

        assertEquals(1, DeicingLogic.computePatchOffsets(0).size());
        assertEquals(25, DeicingLogic.computePatchOffsets(2).size());
    }

    @Test
    void determinesMeltOutcomesForSnowAndIce() {
        assertEquals(DeicingLogic.MeltOutcome.TO_AIR, DeicingLogic.determineOutcome(DeicingLogic.ColdBlockKind.SNOW, false));
        assertEquals(DeicingLogic.MeltOutcome.TO_WATER, DeicingLogic.determineOutcome(DeicingLogic.ColdBlockKind.ICE, false));
        assertEquals(DeicingLogic.MeltOutcome.TO_AIR, DeicingLogic.determineOutcome(DeicingLogic.ColdBlockKind.ICE, true));
        assertEquals(DeicingLogic.MeltOutcome.NONE, DeicingLogic.determineOutcome(DeicingLogic.ColdBlockKind.NONE, false));
    }

    @Test
    void protectionTrackerExpiresAfterConfiguredTicks() {
        DeicingProtectionTracker.clearAll();
        String dim = "minecraft:overworld";
        long pos = 42L;

        DeicingProtectionTracker.markProtected(dim, pos, 1000L, 600);
        assertTrue(DeicingProtectionTracker.isProtected(dim, pos, 1000L));
        assertTrue(DeicingProtectionTracker.isProtected(dim, pos, 1599L));
        assertEquals(List.of(pos), DeicingProtectionTracker.getActiveProtectedPositions(dim, 1599L));
        assertTrue(DeicingProtectionTracker.getActiveProtectedPositions(dim, 1600L).isEmpty());
        assertFalse(DeicingProtectionTracker.isProtected(dim, pos, 1600L));
        assertFalse(DeicingProtectionTracker.isProtected("minecraft:the_nether", pos, 1200L));
        DeicingProtectionTracker.clearAll();
    }
}
