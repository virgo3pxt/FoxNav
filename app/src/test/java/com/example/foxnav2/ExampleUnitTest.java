package com.example.foxnav2;

import static org.junit.Assert.*;
import org.junit.Test;

/**
 * Basic sanity checks. Detailed tests are in AlertLogicTest and BleParserTest.
 */
public class ExampleUnitTest {

    @Test
    public void addition_isCorrect() {
        assertEquals(4, 2 + 2);
    }

    @Test
    public void alertLogic_canBeInstantiated() {
        AlertLogic logic = new AlertLogic();
        assertNotNull(logic);
    }

    @Test
    public void alertLogic_initialState_noFlags() {
        AlertLogic logic = new AlertLogic();
        assertFalse(logic.isAlert1mTriggered());
        assertFalse(logic.isAlert2mTriggered());
        assertFalse(logic.isAlert3mTriggered());
    }
}