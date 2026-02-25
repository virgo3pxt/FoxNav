package com.example.foxnav2;

import static org.junit.Assert.*;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

/**
 * Unit tests for the BLE message parsing logic used in
 * MainActivity.gattCallback.onCharacteristicChanged().
 *
 * The parsing rule: messages starting with "DIST:" followed by a decimal
 * number are valid; anything else is ignored.
 *
 * These tests run on the JVM — no Android or device needed.
 */
public class BleParserTest {

    // ---- Helper: mirrors the parsing logic in onCharacteristicChanged ----

    private static final String PREFIX = "DIST:";

    /**
     * @return parsed distance, or Double.NaN if the message is invalid.
     */
    private double parse(byte[] bytes) {
        if (bytes == null || bytes.length == 0)
            return Double.NaN;
        String msg = new String(bytes, StandardCharsets.UTF_8).trim();
        if (!msg.startsWith(PREFIX))
            return Double.NaN;
        try {
            return Double.parseDouble(msg.substring(PREFIX.length()));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    // ---- Valid messages --------------------------------------------------

    @Test
    public void validDistMessage_parsed() {
        byte[] payload = "DIST:2.50".getBytes(StandardCharsets.UTF_8);
        assertEquals(2.50, parse(payload), 0.001);
    }

    @Test
    public void integerDistMessage_parsed() {
        byte[] payload = "DIST:3".getBytes(StandardCharsets.UTF_8);
        assertEquals(3.0, parse(payload), 0.001);
    }

    @Test
    public void zeroDistance_parsed() {
        byte[] payload = "DIST:0.00".getBytes(StandardCharsets.UTF_8);
        assertEquals(0.0, parse(payload), 0.001);
    }

    @Test
    public void messageWithTrailingNewline_trimmed() {
        byte[] payload = "DIST:1.00\n".getBytes(StandardCharsets.UTF_8);
        assertEquals(1.00, parse(payload), 0.001);
    }

    @Test
    public void messageWithLeadingWhitespace_trimmed() {
        byte[] payload = "  DIST:0.75".getBytes(StandardCharsets.UTF_8);
        // leading whitespace: trimmed → message starts with DIST:
        assertEquals(0.75, parse(payload), 0.001);
    }

    @Test
    public void largeDistance_parsed() {
        byte[] payload = "DIST:999.99".getBytes(StandardCharsets.UTF_8);
        assertEquals(999.99, parse(payload), 0.001);
    }

    // ---- Invalid / robustness --------------------------------------------

    @Test
    public void nonDistMessage_returnsNaN() {
        byte[] payload = "HELLO".getBytes(StandardCharsets.UTF_8);
        assertTrue(Double.isNaN(parse(payload)));
    }

    @Test
    public void emptyString_returnsNaN() {
        byte[] payload = "".getBytes(StandardCharsets.UTF_8);
        assertTrue(Double.isNaN(parse(payload)));
    }

    @Test
    public void nullPayload_returnsNaN() {
        assertTrue(Double.isNaN(parse(null)));
    }

    @Test
    public void malformedNumber_returnsNaN() {
        byte[] payload = "DIST:abc".getBytes(StandardCharsets.UTF_8);
        assertTrue(Double.isNaN(parse(payload)));
    }

    @Test
    public void distPrefixOnly_returnsNaN() {
        byte[] payload = "DIST:".getBytes(StandardCharsets.UTF_8);
        assertTrue(Double.isNaN(parse(payload)));
    }

    @Test
    public void partialPrefix_returnsNaN() {
        byte[] payload = "DIS:2.5".getBytes(StandardCharsets.UTF_8);
        assertTrue(Double.isNaN(parse(payload)));
    }

    @Test
    public void negativeDistance_parsed() {
        // Negative values should parse (AlertLogic handles edge case)
        byte[] payload = "DIST:-1.0".getBytes(StandardCharsets.UTF_8);
        assertEquals(-1.0, parse(payload), 0.001);
    }
}
