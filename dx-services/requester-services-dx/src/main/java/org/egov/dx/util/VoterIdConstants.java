package org.egov.dx.util;

/**
 * Centralized constants for Voter ID (EPIC) validation and verification operations in {@code requester-services-dx}.
 *
 * <p>Covers EPIC regex formats, field length limits, masking tokens, MDMS module identifiers,
 * vendor status codes, HTTP header names, and standardized error codes/messages.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public final class VoterIdConstants {

    private VoterIdConstants() {
        // Prevent instantiation of constants utility class
    }

    /* -------------------------------------------------------------------------
     * Validation Regular Expressions & Field Constraints
     * ---------------------------------------------------------------------- */

    /** Standard ECI 10-character uppercase EPIC format: 3 letters followed by 7 digits (e.g. {@code ABC1234567}). */
    public static final String VOTER_ID_REGEX = "^[A-Z]{3}[0-9]{7}$";

    /** Case-insensitive EPIC input pattern accepted by request DTO validation before normalization. */
    public static final String VOTER_ID_INPUT_REGEX = "^[A-Za-z]{3}[0-9]{7}$";

    /** Regex collapsing consecutive whitespace characters during electorial name comparison. */
    public static final String MULTI_WHITESPACE_REGEX = "\\s+";

    /** Single ASCII space used when normalizing elector names. */
    public static final String SINGLE_SPACE = " ";

    /** Exact character length of a standard Indian EPIC / Voter ID number. */
    public static final int VOTER_ID_LENGTH = 10;

    /** Maximum permitted length for elector full name in verification requests. */
    public static final int MAX_FULL_NAME_LENGTH = 200;

    /** Maximum permitted length for elector state name in verification requests. */
    public static final int MAX_STATE_LENGTH = 100;

    /** Maximum permitted length for municipal tenant identifier. */
    public static final int MAX_TENANT_ID_LENGTH = 64;

    /** Minimum permitted length for municipal tenant identifier. */
    public static final int MIN_TENANT_ID_LENGTH = 2;

    /* -------------------------------------------------------------------------
     * Masking Constants
     * ---------------------------------------------------------------------- */

    /** Minimum length required for partial edge masking; shorter values are fully masked. */
    public static final int MIN_MASKABLE_LENGTH = 6;

    /** Number of leading EPIC characters retained when masking a 10-character Voter ID. */
    public static final int MASK_PREFIX_LENGTH = 3;

    /** Start index of trailing characters retained when masking a 10-character Voter ID. */
    public static final int MASK_SUFFIX_START = 7;

    /** Fallback leading/trailing character count retained for non-10-character strings. */
    public static final int MASK_FALLBACK_EDGE_LENGTH = 2;

    /** Masking placeholder token placed over hidden middle characters. */
    public static final String MASK_TOKEN = "****";

    /** Fallback masked representation returned when EPIC input is null or blank. */
    public static final String DEFAULT_MASKED_VOTER_ID = "XXX****XXX";

    /** Fallback masked representation returned when EPIC input is shorter than {@link #MIN_MASKABLE_LENGTH}. */
    public static final String SHORT_MASKED_VOTER_ID = "******";

    /* -------------------------------------------------------------------------
     * Status & Source Identifiers
     * ---------------------------------------------------------------------- */

    /** Vendor status description for successful gateway calls. */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /** Vendor status description for failed gateway calls. */
    public static final String STATUS_FAILURE = "FAILURE";

    /** Domain status indicating the Voter ID is valid and active. */
    public static final String STATUS_VALID = "VALID";

    /** Domain status indicating the Voter ID is invalid, deleted, or not found. */
    public static final String STATUS_INVALID = "INVALID";

    /** Elector status value representing an active electoral roll entry. */
    public static final String STATUS_ACTIVE = "Active";

    /** Elector status value representing an inactive electoral roll entry. */
    public static final String STATUS_INACTIVE = "Inactive";

    /** Elector status value representing a deleted electoral roll entry. */
    public static final String STATUS_DELETED = "Deleted";

    /** Vendor status code returned by the mock adapter for matched records. */
    public static final String VENDOR_STATUS_CODE_SUCCESS = "1";

    /** Vendor status code returned by the mock adapter for unmatched or invalid records. */
    public static final String VENDOR_STATUS_CODE_FAILURE = "0";

    /** Verification source identifier when handled by the mock adapter. */
    public static final String SOURCE_MOCK = "MOCK";

    /** Verification source identifier when handled by the live ECI adapter. */
    public static final String SOURCE_LIVE_ECI = "LIVE_ECI";

    /** MDMS verification configuration service type code for Voter ID. */
    public static final String MDMS_SERVICE_VOTER_ID = "VOTER_ID";

    /* -------------------------------------------------------------------------
     * HTTP Headers
     * ---------------------------------------------------------------------- */

    /** HTTP header name carrying the Voter ID gateway API key. */
    public static final String HEADER_API_KEY = "x-api-key";

    /** HTTP header name carrying the optional Voter ID gateway API secret. */
    public static final String HEADER_API_SECRET = "x-api-secret";

    /* -------------------------------------------------------------------------
     * Error Codes
     * ---------------------------------------------------------------------- */

    /** Error code for malformed requests or missing configuration properties. */
    public static final String ERR_CODE_INVALID_REQUEST = "INVALID_VOTER_ID_REQUEST";

    /** Error code for blank or syntactically invalid EPIC numbers. */
    public static final String ERR_CODE_INVALID_FORMAT = "INVALID_VOTER_ID_FORMAT";

    /** Error code when no active record exists for the requested EPIC number. */
    public static final String ERR_CODE_RECORD_NOT_FOUND = "ECI-VOTER-4001";

    /** Error code for upstream ECI gateway transport or HTTP failures. */
    public static final String ERR_CODE_GATEWAY_ERROR = "VOTER_ID_GATEWAY_ERROR";

    /** Error code when Voter ID verification is disabled in MDMS for the requested tenant. */
    public static final String ERR_CODE_TENANT_DISABLED = "VERIFICATION_DISABLED_FOR_TENANT";

    /* -------------------------------------------------------------------------
     * Error & Informational Messages
     * ---------------------------------------------------------------------- */

    /** Error message when request payload or RequestInfo is null. */
    public static final String MSG_INVALID_REQUEST = "Voter ID verification request or RequestInfo cannot be null";

    /** Error message when EPIC number is missing or blank. */
    public static final String MSG_BLANK_VOTER_ID = "Voter ID (EPIC) number is mandatory";

    /** Error message when EPIC number does not match {@link #VOTER_ID_REGEX}. */
    public static final String MSG_INVALID_FORMAT = "Invalid Voter ID (EPIC) format. Must be a 10-character alphanumeric code (3 uppercase letters followed by 7 digits, e.g., ABC1234567).";

    /** Error message when elector full name exceeds {@link #MAX_FULL_NAME_LENGTH}. */
    public static final String MSG_FULL_NAME_TOO_LONG = "Full name cannot exceed 200 characters.";

    /** Error message when state name exceeds {@link #MAX_STATE_LENGTH}. */
    public static final String MSG_STATE_TOO_LONG = "State cannot exceed 100 characters.";

    /** Error message when tenant ID length is outside configured bounds. */
    public static final String MSG_INVALID_TENANT_ID_LENGTH = "Tenant ID must be between 2 and 64 characters";

    /** Message returned when Voter ID does not exist or has been deleted. */
    public static final String MSG_RECORD_NOT_FOUND = "Voter ID does not exist or is deleted in electoral roll records.";

    /** Fallback message when upstream Voter ID gateway returns an empty response. */
    public static final String MSG_GATEWAY_ERROR = "Unable to process Voter ID verification with ECI gateway.";

    /** Informational message returned when Voter ID is active in electoral rolls. */
    public static final String MSG_VALID_VOTER_ID = "Voter ID is valid and active in electoral roll records.";

    /** Informational message returned when Voter ID is inactive or deleted. */
    public static final String MSG_INVALID_VOTER_ID = "Voter ID is invalid or inactive in electoral roll records.";

    /** Prefix for upstream HTTP error messages from ECI gateway. */
    public static final String MSG_GATEWAY_HTTP_ERROR_PREFIX = "ECI Voter ID gateway failed with status ";

    /** Format template for MDMS tenant disabled error message. */
    public static final String MSG_TENANT_DISABLED_FORMAT = "Voter ID verification is not enabled for tenant: %s in MDMS configuration.";

    /** Configuration error when connect timeout is missing. */
    public static final String MSG_CONNECT_TIMEOUT_MISSING = "voterid.verification.connect.timeout is not configured";

    /** Configuration error when read timeout is missing. */
    public static final String MSG_READ_TIMEOUT_MISSING = "voterid.verification.read.timeout is not configured";

    /** Configuration error when base URL is missing. */
    public static final String MSG_BASE_URL_MISSING = "voterid.verification.base.url is not configured";

    /** Configuration error when endpoint path is missing. */
    public static final String MSG_PATH_MISSING = "voterid.verification.path is not configured";

    /** Configuration error when API key is missing. */
    public static final String MSG_API_KEY_MISSING = "voterid.verification.api.key is not configured";

    /** Configuration error when mock records JSON path is missing. */
    public static final String MSG_MOCK_PATH_MISSING = "voterid.verification.mock.records.path is not configured in application.properties";

    /** Prefix for missing mock Voter ID records resource error messages. */
    public static final String MSG_MOCK_RESOURCE_NOT_FOUND_PREFIX = "Mock Voter ID records resource not found at configured path: ";

    /** Error message when mock Voter ID records JSON cannot be loaded. */
    public static final String MSG_MOCK_LOAD_FAILED = "Failed to load mock Voter ID records";
}
