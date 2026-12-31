package org.egov.dx.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link VoterIdUtils} covering normalization, format validation, and PII masking.
 */
class VoterIdUtilsTest {

    /** Verifies whitespace trimming, uppercase normalization, and blank handling. */
    @Test
    void testNormalizeVoterId() {
        assertNull(VoterIdUtils.normalizeVoterId(null));
        assertNull(VoterIdUtils.normalizeVoterId("   "));
        assertEquals("ABC1234567", VoterIdUtils.normalizeVoterId(" abc1234567 "));
    }

    /** Verifies 10-character EPIC pattern validation against valid and malformed inputs. */
    @Test
    void testIsValidVoterId() {
        assertTrue(VoterIdUtils.isValidVoterId("ABC1234567"));
        assertTrue(VoterIdUtils.isValidVoterId("dlf0123456"));
        assertFalse(VoterIdUtils.isValidVoterId(null));
        assertFalse(VoterIdUtils.isValidVoterId("AB1234567"));
        assertFalse(VoterIdUtils.isValidVoterId("1231234567"));
        assertFalse(VoterIdUtils.isValidVoterId("ABCD123456"));
    }

    /** Verifies EPIC masking hides middle digits while keeping prefix/suffix characters. */
    @Test
    void testMaskVoterId() {
        assertEquals(VoterIdConstants.DEFAULT_MASKED_VOTER_ID, VoterIdUtils.maskVoterId(null));
        assertEquals(VoterIdConstants.SHORT_MASKED_VOTER_ID, VoterIdUtils.maskVoterId("ABC12"));
        assertEquals("ABC****567", VoterIdUtils.maskVoterId("ABC1234567"));
        assertEquals("ABC****567", VoterIdUtils.maskVoterId(" abc1234567 "));
    }
}
