package com.example.foxnav2;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for AlertLogic — the core obstacle-detection state machine.
 * Runs on the JVM with no Android device or emulator needed.
 *
 * Coverage:
 * - Normal alert progression (3 m → 2 m → 1 m)
 * - Hysteresis reset behaviour
 * - Flag cascade when 1 m is hit directly
 * - Boundary values (exact thresholds)
 * - Robustness (negative distance, very large distance)
 * - No spurious re-triggers after flags are set
 */
public class AlertLogicTest {

    private AlertLogic logic;

    @Before
    public void setUp() {
        logic = new AlertLogic();
    }

    // ---- Basic alert progression ----------------------------------------

    @Test
    public void noAlert_whenDistanceAboveHysteresis() {
        AlertLogic.AlertLevel level = logic.process(5.0);
        assertEquals(AlertLogic.AlertLevel.NONE, level);
    }

    @Test
    public void alert3m_triggeredOnFirstEntry() {
        AlertLogic.AlertLevel level = logic.process(2.9);
        assertEquals(AlertLogic.AlertLevel.THREE_METERS, level);
    }

    @Test
    public void alert3m_notRetriggered() {
        logic.process(2.9); // first pass — triggers 3 m
        AlertLogic.AlertLevel level = logic.process(2.8); // second pass — same zone
        assertNull("3 m alert must not fire twice", level);
    }

    @Test
    public void alert2m_triggeredOnFirstEntry() {
        logic.process(2.9); // arm 3 m
        AlertLogic.AlertLevel level = logic.process(1.9); // enter 2 m zone
        assertEquals(AlertLogic.AlertLevel.TWO_METERS, level);
    }

    @Test
    public void alert2m_notRetriggered() {
        logic.process(2.9);
        logic.process(1.9); // triggers 2 m
        AlertLogic.AlertLevel level = logic.process(1.8);
        assertNull("2 m alert must not fire twice", level);
    }

    @Test
    public void alert1m_triggeredOnFirstEntry() {
        logic.process(2.9);
        logic.process(1.9);
        AlertLogic.AlertLevel level = logic.process(0.9);
        assertEquals(AlertLogic.AlertLevel.ONE_METER, level);
    }

    @Test
    public void alert1m_setsAllFlags() {
        // Jump straight to 0.5 m — all three flags should be set
        logic.process(0.5);
        assertTrue(logic.isAlert1mTriggered());
        assertTrue(logic.isAlert2mTriggered());
        assertTrue(logic.isAlert3mTriggered());
    }

    // ---- Hysteresis reset -----------------------------------------------

    @Test
    public void hysteresisReset_clearsFlags() {
        logic.process(0.5); // set all flags
        logic.process(4.0); // above HYSTERESIS_RESET → reset
        assertFalse(logic.isAlert1mTriggered());
        assertFalse(logic.isAlert2mTriggered());
        assertFalse(logic.isAlert3mTriggered());
    }

    @Test
    public void hysteresisReset_allowsRetrigger() {
        logic.process(0.5);
        logic.process(4.0); // reset
        AlertLogic.AlertLevel level = logic.process(2.9); // should retrigger 3 m
        assertEquals(AlertLogic.AlertLevel.THREE_METERS, level);
    }

    @Test
    public void reset_method_clearsAllFlags() {
        logic.process(0.5);
        logic.reset();
        assertFalse(logic.isAlert1mTriggered());
        assertFalse(logic.isAlert2mTriggered());
        assertFalse(logic.isAlert3mTriggered());
    }

    // ---- Exact boundary values ------------------------------------------

    @Test
    public void boundaryAt3m_exact() {
        AlertLogic.AlertLevel level = logic.process(3.0);
        assertEquals(AlertLogic.AlertLevel.THREE_METERS, level);
    }

    @Test
    public void boundaryAt2m_exact() {
        logic.process(2.9); // arm 3 m first
        AlertLogic.AlertLevel level = logic.process(2.0);
        assertEquals(AlertLogic.AlertLevel.TWO_METERS, level);
    }

    @Test
    public void boundaryAt1m_exact() {
        logic.process(2.9);
        logic.process(1.9);
        AlertLogic.AlertLevel level = logic.process(1.0);
        assertEquals(AlertLogic.AlertLevel.ONE_METER, level);
    }

    @Test
    public void boundaryAtHysteresis_exact_doesNotReset() {
        // 3.2 m is the threshold; exactly 3.2 DOES reset (d > 3.2 is false for d==3.2,
        // but the code uses d > HYSTERESIS_RESET which is strictly greater)
        logic.process(0.5); // set all flags
        // 3.2 is NOT > 3.2, so flags should remain set
        AlertLogic.AlertLevel level = logic.process(3.2);
        // 3.2 > 3.0 so no 3 m alert either; flags still set → null returned
        assertNull("Exact hysteresis boundary must not reset flags", level);
        assertTrue(logic.isAlert3mTriggered());
    }

    @Test
    public void justAboveHysteresis_doesReset() {
        logic.process(0.5);
        AlertLogic.AlertLevel level = logic.process(3.21);
        assertEquals(AlertLogic.AlertLevel.NONE, level);
        assertFalse(logic.isAlert3mTriggered());
    }

    // ---- Robustness -----------------------------------------------------

    @Test
    public void negativeDist_triggersOneM() {
        // Negative distance should behave like a very close obstacle
        AlertLogic.AlertLevel level = logic.process(-0.5);
        assertEquals(AlertLogic.AlertLevel.ONE_METER, level);
    }

    @Test
    public void veryLargeDist_noAlert() {
        AlertLogic.AlertLevel level = logic.process(999.0);
        assertEquals(AlertLogic.AlertLevel.NONE, level);
    }

    @Test
    public void zeroDist_triggersOneM() {
        AlertLogic.AlertLevel level = logic.process(0.0);
        assertEquals(AlertLogic.AlertLevel.ONE_METER, level);
    }
}
