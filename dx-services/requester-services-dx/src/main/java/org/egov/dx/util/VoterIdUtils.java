package org.egov.dx.util;

import org.apache.commons.lang3.StringUtils;

import java.util.regex.Pattern;

/**
 * Utility helpers for Voter ID (EPIC) format validation, normalization, and PII masking.
 *
 * <p>Uses {@link VoterIdConstants} for standard EPIC lengths, regex rules, and masking bounds.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public final class VoterIdUtils {

    private static final Pattern VOTER_ID_PATTERN = Pattern.compile(VoterIdConstants.VOTER_ID_REGEX);

    private VoterIdUtils() {
        // Prevent instantiation of utility class
    }

    /**
     * Normalizes an EPIC / Voter ID string by trimming surrounding whitespace and converting to uppercase.
     *
     * @param epicNumber raw Voter ID string
     * @return trimmed uppercase EPIC string, or {@code null} if input is blank
     */
    public static String normalizeVoterId(String epicNumber) {
        if (StringUtils.isBlank(epicNumber)) {
            return null;
        }
        return epicNumber.trim().toUpperCase();
    }

    /**
     * Validates whether the given Voter ID conforms to the 10-character ECI EPIC format
     * defined in {@link VoterIdConstants#VOTER_ID_REGEX}.
     *
     * @param epicNumber raw or normalized Voter ID
     * @return {@code true} if syntactically valid, {@code false} otherwise
     */
    public static boolean isValidVoterId(String epicNumber) {
        String normalized = normalizeVoterId(epicNumber);
        if (normalized == null || normalized.length() != VoterIdConstants.VOTER_ID_LENGTH) {
            return false;
        }
        return VOTER_ID_PATTERN.matcher(normalized).matches();
    }

    /**
     * Masks a Voter ID for safe logging and public telemetry (e.g. {@code ABC1234567} -> {@code ABC****567}).
     *
     * @param epicNumber raw or normalized Voter ID
     * @return safely masked Voter ID string
     */
    public static String maskVoterId(String epicNumber) {
        if (StringUtils.isBlank(epicNumber)) {
            return VoterIdConstants.DEFAULT_MASKED_VOTER_ID;
        }
        String normalized = epicNumber.trim().toUpperCase();
        if (normalized.length() < VoterIdConstants.MIN_MASKABLE_LENGTH) {
            return VoterIdConstants.SHORT_MASKED_VOTER_ID;
        }
        if (normalized.length() == VoterIdConstants.VOTER_ID_LENGTH) {
            return normalized.substring(0, VoterIdConstants.MASK_PREFIX_LENGTH)
                    + VoterIdConstants.MASK_TOKEN
                    + normalized.substring(VoterIdConstants.MASK_SUFFIX_START);
        }
        return normalized.substring(0, VoterIdConstants.MASK_FALLBACK_EDGE_LENGTH)
                + VoterIdConstants.MASK_TOKEN
                + normalized.substring(normalized.length() - VoterIdConstants.MASK_FALLBACK_EDGE_LENGTH);
    }
}
