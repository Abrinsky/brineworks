package com.abrinsky.brineworks.hydrology;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesalinationLogicTest {

    @Test
    void unheatedStillIsInactiveAndCoolsDownProgress() {
        DesalinationLogic.StepResult result = DesalinationLogic.step(
                DesalinationLogic.HEAT_NONE,
                1000,
                0,
                4000,
                64,
                25,
                0,
                100,
                2
        );
        assertFalse(result.active());
        assertEquals(24, result.newProgress());
        assertEquals(0, result.distilledProducedMb());
        assertEquals(0, result.saltProduced());
    }

    @Test
    void normalHeatDistillsFullBucketIntoDistilledWaterAndSalt() {
        int input = 1000;
        int output = 0;
        int salt = 0;
        int progress = 0;
        int remainder = 0;

        for (int tick = 0; tick < 400; tick++) {
            DesalinationLogic.StepResult res = DesalinationLogic.step(
                    DesalinationLogic.HEAT_NORMAL,
                    input,
                    output,
                    4000,
                    64 - salt,
                    progress,
                    remainder,
                    100,
                    2
            );
            assertTrue(res.active());
            progress = res.newProgress();
            remainder = res.newSaltRemainderMb();
            input -= res.saltwaterConsumedMb();
            output += res.distilledProducedMb();
            salt += res.saltProduced();
        }

        assertEquals(0, input);
        assertEquals(1000, output);
        assertEquals(2, salt);
        assertEquals(0, remainder);
    }

    @Test
    void superheatedStillRunsTwiceAsFast() {
        int input = 1000;
        int output = 0;
        int salt = 0;
        int progress = 0;
        int remainder = 0;

        for (int tick = 0; tick < 200; tick++) {
            DesalinationLogic.StepResult res = DesalinationLogic.step(
                    DesalinationLogic.HEAT_SUPERHEATED,
                    input,
                    output,
                    4000,
                    64 - salt,
                    progress,
                    remainder,
                    100,
                    2
            );
            progress = res.newProgress();
            remainder = res.newSaltRemainderMb();
            input -= res.saltwaterConsumedMb();
            output += res.distilledProducedMb();
            salt += res.saltProduced();
        }

        assertEquals(0, input);
        assertEquals(1000, output);
        assertEquals(2, salt);
    }

    @Test
    void pausesWhenOutputTankOrSaltSlotIsFull() {
        DesalinationLogic.StepResult fullOut = DesalinationLogic.step(
                DesalinationLogic.HEAT_NORMAL, 1000, 3900, 4000, 64, 50, 0, 100, 2
        );
        assertFalse(fullOut.active());

        DesalinationLogic.StepResult fullSalt = DesalinationLogic.step(
                DesalinationLogic.HEAT_NORMAL, 1000, 0, 4000, 0, 50, 0, 100, 2
        );
        assertFalse(fullSalt.active());
    }
}
