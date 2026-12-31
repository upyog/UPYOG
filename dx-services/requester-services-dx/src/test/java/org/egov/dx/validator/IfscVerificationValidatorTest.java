package org.egov.dx.validator;

import org.egov.common.contract.request.RequestInfo;
import org.egov.dx.util.IfscConstants;
import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link IfscVerificationValidator}.
 */
class IfscVerificationValidatorTest {

    private IfscVerificationValidator validator;

    @BeforeEach
    void setUp() {
        validator = new IfscVerificationValidator();
    }

    /** Verifies valid IFSC request passes validation without exceptions. */
    @Test
    void testValidateIfscRequest_Success() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("SBIN0000691")
                .build();

        assertDoesNotThrow(() -> validator.validateIfscRequest(request));
    }

    /** Verifies null request throws INVALID_IFSC_REQUEST. */
    @Test
    void testValidateIfscRequest_NullRequest() {
        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateIfscRequest(null));
        assertEquals(IfscConstants.ERR_CODE_INVALID_REQUEST, ex.getCode());
    }

    /** Verifies missing RequestInfo throws INVALID_IFSC_REQUEST. */
    @Test
    void testValidateIfscRequest_NullRequestInfo() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .ifsc("SBIN0000691")
                .build();

        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateIfscRequest(request));
        assertEquals(IfscConstants.ERR_CODE_INVALID_REQUEST, ex.getCode());
    }

    /** Verifies blank IFSC throws INVALID_IFSC_FORMAT. */
    @Test
    void testValidateIfscRequest_BlankIfsc() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc(" ")
                .build();

        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateIfscRequest(request));
        assertEquals(IfscConstants.ERR_CODE_INVALID_FORMAT, ex.getCode());
    }

    /** Verifies invalid IFSC syntax throws INVALID_IFSC_FORMAT. */
    @Test
    void testValidateIfscRequest_InvalidFormat() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("SBIN1000691")
                .build();

        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateIfscRequest(request));
        assertEquals(IfscConstants.ERR_CODE_INVALID_FORMAT, ex.getCode());
    }
}
