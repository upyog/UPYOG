package org.egov.dx.util;

import org.apache.commons.lang3.StringUtils;

import java.util.regex.Pattern;

/**
 * Utility helpers for IFSC normalization, RBI format validation, and bank-code extraction.
 *
 * <p>Uses {@link IfscConstants} for standard IFSC length and regex definitions.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public final class IfscUtils {

    private static final Pattern IFSC_PATTERN = Pattern.compile(IfscConstants.IFSC_REGEX);

    private IfscUtils() {
        // Prevent instantiation of utility class
    }

    /**
     * Normalizes an IFSC string by trimming whitespace and converting to uppercase.
     *
     * @param ifsc raw IFSC string
     * @return trimmed uppercase string, or {@code null} if blank
     */
    public static String normalizeIfsc(String ifsc) {
        if (StringUtils.isBlank(ifsc)) {
            return null;
        }
        return ifsc.trim().toUpperCase();
    }

    /**
     * Validates whether the given IFSC code conforms to the RBI 11-character format
     * defined in {@link IfscConstants#IFSC_REGEX}.
     *
     * @param ifsc raw or normalized IFSC string
     * @return {@code true} if syntactically valid, {@code false} otherwise
     */
    public static boolean isValidIfsc(String ifsc) {
        String normalized = normalizeIfsc(ifsc);
        if (normalized == null || normalized.length() != IfscConstants.IFSC_LENGTH) {
            return false;
        }
        return IFSC_PATTERN.matcher(normalized).matches();
    }

    /**
     * Extracts the 4-character bank code prefix from an IFSC string.
     *
     * @param ifsc raw or normalized IFSC code
     * @return 4-character uppercase bank code, or {@code null} if input is too short/blank
     */
    public static String extractBankCode(String ifsc) {
        String normalized = normalizeIfsc(ifsc);
        if (normalized == null || normalized.length() < IfscConstants.BANK_CODE_LENGTH) {
            return null;
        }
        return normalized.substring(0, IfscConstants.BANK_CODE_LENGTH);
    }
}
