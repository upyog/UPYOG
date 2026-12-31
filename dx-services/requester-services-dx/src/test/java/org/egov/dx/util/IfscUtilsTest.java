package org.egov.dx.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link IfscUtils} covering normalization, RBI format validation, and bank code extraction.
 */
class IfscUtilsTest {

    /** Verifies whitespace trimming, uppercase normalization, and blank handling. */
    @Test
    void testNormalizeIfsc() {
        assertNull(IfscUtils.normalizeIfsc(null));
        assertNull(IfscUtils.normalizeIfsc("  "));
        assertEquals("SBIN0000691", IfscUtils.normalizeIfsc(" sbin0000691 "));
    }

    /** Verifies 11-character RBI IFSC format validation. */
    @Test
    void testIsValidIfsc() {
        assertTrue(IfscUtils.isValidIfsc("SBIN0000691"));
        assertTrue(IfscUtils.isValidIfsc("hdfc0000240"));
        assertTrue(IfscUtils.isValidIfsc("ICIC0A0B1C2"));
        assertFalse(IfscUtils.isValidIfsc(null));
        assertFalse(IfscUtils.isValidIfsc("SBIN1000691")); // 5th char must be '0'
        assertFalse(IfscUtils.isValidIfsc("SBI0000691"));   // length 10
        assertFalse(IfscUtils.isValidIfsc("12340000691"));  // first 4 must be alpha
    }

    /** Verifies 4-character bank code extraction from valid and short inputs. */
    @Test
    void testExtractBankCode() {
        assertEquals("SBIN", IfscUtils.extractBankCode("sbin0000691"));
        assertNull(IfscUtils.extractBankCode("SBI"));
        assertNull(IfscUtils.extractBankCode(null));
    }
}
