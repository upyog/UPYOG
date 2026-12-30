package org.egov.dx.util;

/**
 * Centralized constants for IFSC bank and branch lookup operations in {@code requester-services-dx}.
 *
 * <p>Covers RBI IFSC format regexes, length constraints, Razorpay placeholder/header constants,
 * and standardized error codes/messages.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public final class IfscConstants {

    private IfscConstants() {
        // Prevent instantiation of constants utility class
    }

    /* -------------------------------------------------------------------------
     * Validation Regular Expressions & Field Constraints
     * ---------------------------------------------------------------------- */

    /**
     * Standard RBI 11-character uppercase IFSC pattern: 4 uppercase letters (bank code),
     * {@code '0'}, and 6 alphanumeric characters (branch code), e.g. {@code SBIN0000691}.
     */
    public static final String IFSC_REGEX = "^[A-Z]{4}0[A-Z0-9]{6}$";

    /** Case-insensitive IFSC input pattern accepted by request DTO validation before normalization. */
    public static final String IFSC_INPUT_REGEX = "^[A-Za-z]{4}0[A-Za-z0-9]{6}$";

    /** Exact character length of a standard RBI IFSC code. */
    public static final int IFSC_LENGTH = 11;

    /** Number of leading alphabetic characters representing the bank code prefix. */
    public static final int BANK_CODE_LENGTH = 4;

    /** Minimum permitted length for municipal tenant identifier. */
    public static final int MIN_TENANT_ID_LENGTH = 2;

    /** Maximum permitted length for municipal tenant identifier. */
    public static final int MAX_TENANT_ID_LENGTH = 64;

    /* -------------------------------------------------------------------------
     * Status, Source & Protocol Constants
     * ---------------------------------------------------------------------- */

    /** Domain status indicating the IFSC code resolved successfully. */
    public static final String STATUS_VALID = "VALID";

    /** Domain status indicating the IFSC code is invalid or was not found. */
    public static final String STATUS_INVALID = "INVALID";

    /** Verification source identifier for the live Razorpay / RBI IFSC API. */
    public static final String SOURCE_LIVE_RAZORPAY = "LIVE_RAZORPAY";

    /** URI path template placeholder replaced with the normalized IFSC code. */
    public static final String PATH_PLACEHOLDER_IFSC = "{ifsc}";

    /** Optional HTTP header name for gateways requiring an API key. */
    public static final String HEADER_API_KEY = "x-api-key";

    /* -------------------------------------------------------------------------
     * Error Codes
     * ---------------------------------------------------------------------- */

    /** Error code for malformed requests or missing configuration properties. */
    public static final String ERR_CODE_INVALID_REQUEST = "INVALID_IFSC_REQUEST";

    /** Error code for blank or syntactically invalid IFSC codes. */
    public static final String ERR_CODE_INVALID_FORMAT = "INVALID_IFSC_FORMAT";

    /** Error code when the IFSC code is not present in the RBI / Razorpay directory. */
    public static final String ERR_CODE_RECORD_NOT_FOUND = "IFSC-4001";

    /** Error code for upstream IFSC gateway HTTP or transport errors. */
    public static final String ERR_CODE_GATEWAY_ERROR = "IFSC_GATEWAY_ERROR";

    /* -------------------------------------------------------------------------
     * Error & Informational Messages
     * ---------------------------------------------------------------------- */

    /** Error message when request payload or RequestInfo is null. */
    public static final String MSG_INVALID_REQUEST = "IFSC lookup request or RequestInfo cannot be null";

    /** Error message when IFSC code is missing or blank. */
    public static final String MSG_BLANK_IFSC = "IFSC code is mandatory";

    /** Error message when IFSC code does not conform to {@link #IFSC_REGEX}. */
    public static final String MSG_INVALID_FORMAT = "Invalid IFSC format. Must be an 11-character alphanumeric code with '0' as the 5th character (e.g., SBIN0000691).";

    /** Error message when tenant ID length is outside configured bounds. */
    public static final String MSG_INVALID_TENANT_ID_LENGTH = "Tenant ID must be between 2 and 64 characters";

    /** Error message returned when upstream API responds with 404 Not Found. */
    public static final String MSG_RECORD_NOT_FOUND = "IFSC code was not found in RBI / bank branch directory.";

    /** Fallback error message when upstream IFSC gateway returns an empty response. */
    public static final String MSG_GATEWAY_ERROR = "Unable to retrieve branch details from IFSC gateway.";

    /** Informational message returned when IFSC details are resolved successfully. */
    public static final String MSG_VALID_IFSC = "IFSC details retrieved successfully.";

    /** Prefix for upstream HTTP error messages from IFSC gateway. */
    public static final String MSG_GATEWAY_HTTP_ERROR_PREFIX = "IFSC gateway failed with status ";

    /** Configuration error when connect timeout is missing. */
    public static final String MSG_CONNECT_TIMEOUT_MISSING = "ifsc.verification.connect.timeout is not configured";

    /** Configuration error when read timeout is missing. */
    public static final String MSG_READ_TIMEOUT_MISSING = "ifsc.verification.read.timeout is not configured";

    /** Configuration error when base URL is missing. */
    public static final String MSG_BASE_URL_MISSING = "ifsc.verification.base.url is not configured";

    /** Configuration error when endpoint path is missing. */
    public static final String MSG_PATH_MISSING = "ifsc.verification.path is not configured";
}
