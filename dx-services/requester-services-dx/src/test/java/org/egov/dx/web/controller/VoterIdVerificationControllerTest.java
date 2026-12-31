package org.egov.dx.web.controller;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.dx.service.VoterIdVerificationService;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.web.models.VoterIdDetails;
import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.dx.web.models.VoterIdVerificationResponse;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link VoterIdVerificationController}.
 */
class VoterIdVerificationControllerTest {

    private VoterIdVerificationService voterIdVerificationService;
    private VoterIdVerificationController controller;

    @BeforeEach
    void setUp() {
        voterIdVerificationService = mock(VoterIdVerificationService.class);
        controller = new VoterIdVerificationController(voterIdVerificationService);
    }

    /** Verifies controller delegates POST /_verify to service and returns HTTP 200 OK. */
    @Test
    void testVerifyVoterId_DelegatesToServiceAndReturnsOk() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("ABC1234567")
                .tenantId("pg.citya")
                .build();

        VoterIdVerificationResponse expected = VoterIdVerificationResponse.builder()
                .responseInfo(new ResponseInfo())
                .isVerified(true)
                .isValid(true)
                .status(VoterIdConstants.STATUS_VALID)
                .maskedEpicNumber("ABC****567")
                .voterDetails(VoterIdDetails.builder()
                        .maskedEpicNumber("ABC****567")
                        .status(VoterIdConstants.STATUS_ACTIVE)
                        .fullName("AARAV SHARMA")
                        .build())
                .build();

        when(voterIdVerificationService.verifyVoterId(request)).thenReturn(expected);

        ResponseEntity<VoterIdVerificationResponse> responseEntity = controller.verifyVoterId(request);
        assertNotNull(responseEntity);
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(expected, responseEntity.getBody());
        verify(voterIdVerificationService, times(1)).verifyVoterId(request);
    }

    /** Verifies service validation exceptions propagate out of the controller handler. */
    @Test
    void testVerifyVoterId_WhenServiceThrowsException() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("INVALID")
                .build();

        when(voterIdVerificationService.verifyVoterId(request))
                .thenThrow(new CustomException(VoterIdConstants.ERR_CODE_INVALID_FORMAT, VoterIdConstants.MSG_INVALID_FORMAT));

        assertThrows(CustomException.class, () -> controller.verifyVoterId(request));
    }
}
