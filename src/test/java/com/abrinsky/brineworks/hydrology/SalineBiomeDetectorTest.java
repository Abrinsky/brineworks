package com.abrinsky.brineworks.hydrology;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalineBiomeDetectorTest {

    @Test
    void detectsOceanAndBeachTagsAsSaline() {
        assertTrue(SalineBiomeDetector.isSalineBiome(true, false));
        assertTrue(SalineBiomeDetector.isSalineBiome(false, true));
        assertTrue(SalineBiomeDetector.isSalineBiome(true, true));
        assertFalse(SalineBiomeDetector.isSalineBiome(false, false));
    }

    @Test
    void classifiesBiomeIdsAccurately() {
        assertTrue(SalineBiomeDetector.isSalineBiomeId("minecraft:ocean"));
        assertTrue(SalineBiomeDetector.isSalineBiomeId("minecraft:deep_lukewarm_ocean"));
        assertTrue(SalineBiomeDetector.isSalineBiomeId("minecraft:frozen_ocean"));
        assertTrue(SalineBiomeDetector.isSalineBiomeId("minecraft:beach"));
        assertTrue(SalineBiomeDetector.isSalineBiomeId("minecraft:snowy_beach"));
        assertTrue(SalineBiomeDetector.isSalineBiomeId("minecraft:stony_shore"));

        assertFalse(SalineBiomeDetector.isSalineBiomeId("minecraft:river"));
        assertFalse(SalineBiomeDetector.isSalineBiomeId("minecraft:plains"));
        assertFalse(SalineBiomeDetector.isSalineBiomeId("minecraft:desert"));
        assertFalse(SalineBiomeDetector.isSalineBiomeId("minecraft:swamp"));
        assertFalse(SalineBiomeDetector.isSalineBiomeId(""));
        assertFalse(SalineBiomeDetector.isSalineBiomeId(null));
    }
}
