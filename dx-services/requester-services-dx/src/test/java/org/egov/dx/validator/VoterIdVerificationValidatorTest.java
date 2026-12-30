package org.egov.dx.validator;

import org.egov.common.contract.request.RequestInfo;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link VoterIdVerificationValidator}.
 */
class VoterIdVerificationValidatorTest {

    private VoterIdVerificationValidator validator;

    @BeforeEach
    void setUp() {
        validator = new VoterIdVerificationValidator();
    }

    /** Verifies a well-formed request passes validation without exceptions. */
    @Test
    void testValidateVoterIdRequest_Success() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("ABC1234567")
                .tenantId("pg.citya")
                .build();

        assertDoesNotThrow(() -> validator.validateVoterIdRequest(request));
    }

    /** Verifies null request payload throws INVALID_VOTER_ID_REQUEST. */
    @Test
    void testValidateVoterIdRequest_NullRequest() {
        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateVoterIdRequest(null));
        assertEquals(VoterIdConstants.ERR_CODE_INVALID_REQUEST, ex.getCode());
    }

    /** Verifies missing RequestInfo throws INVALID_VOTER_ID_REQUEST. */
    @Test
    void testValidateVoterIdRequest_NullRequestInfo() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .epicNumber("ABC1234567")
                .build();

        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateVoterIdRequest(request));
        assertEquals(VoterIdConstants.ERR_CODE_INVALID_REQUEST, ex.getCode());
    }

    /** Verifies blank EPIC number throws INVALID_VOTER_ID_FORMAT. */
    @Test
    void testValidateVoterIdRequest_BlankEpic() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber(" ")
                .build();

        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateVoterIdRequest(request));
        assertEquals(VoterIdConstants.ERR_CODE_INVALID_FORMAT, ex.getCode());
    }

    /** Verifies malformed EPIC format throws INVALID_VOTER_ID_FORMAT. */
    @Test
    void testValidateVoterIdRequest_InvalidEpicFormat() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("INVALID123")
                .build();

        CustomException ex = assertThrows(CustomException.class,
                () -> validator.validateVoterIdRequest(request));
        assertEquals(VoterIdConstants.ERR_CODE_INVALID_FORMAT, ex.getCode());
    }
}
