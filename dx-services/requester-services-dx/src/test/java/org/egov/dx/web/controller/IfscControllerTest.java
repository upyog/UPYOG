package org.egov.dx.web.controller;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.dx.service.IfscLookupService;
import org.egov.dx.util.IfscConstants;
import org.egov.dx.web.models.IfscDetails;
import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.dx.web.models.IfscLookupResponse;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link IfscController}.
 */
class IfscControllerTest {

    private IfscLookupService ifscLookupService;
    private IfscController controller;

    @BeforeEach
    void setUp() {
        ifscLookupService = mock(IfscLookupService.class);
        controller = new IfscController(ifscLookupService);
    }

    /** Verifies POST /_search delegates to service and returns full bank details with HTTP 200 OK. */
    @Test
    void testLookupIfsc_PostDelegatesToServiceAndReturnsAllDetails() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("SBIN0000691")
                .build();

        IfscLookupResponse expected = IfscLookupResponse.builder()
                .responseInfo(new ResponseInfo())
                .isValid(true)
                .isVerified(true)
                .status(IfscConstants.STATUS_VALID)
                .ifsc("SBIN0000691")
                .bankDetails(IfscDetails.builder()
                        .ifsc("SBIN0000691")
                        .bank("State Bank of India")
                        .bankCode("SBIN")
                        .branch("New Delhi Main Branch")
                        .micr("110002087")
                        .upi(true)
                        .rtgs(true)
                        .neft(true)
                        .imps(true)
                        .build())
                .build();

        when(ifscLookupService.lookupIfsc(request)).thenReturn(expected);

        ResponseEntity<IfscLookupResponse> responseEntity = controller.lookupIfsc(request);
        assertNotNull(responseEntity);
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(expected, responseEntity.getBody());
        verify(ifscLookupService, times(1)).lookupIfsc(request);
    }

    /** Verifies service validation exceptions propagate cleanly from controller. */
    @Test
    void testLookupIfsc_WhenServiceThrowsException() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("INVALID")
                .build();

        when(ifscLookupService.lookupIfsc(request))
                .thenThrow(new CustomException(IfscConstants.ERR_CODE_INVALID_FORMAT, IfscConstants.MSG_INVALID_FORMAT));

        assertThrows(CustomException.class, () -> controller.lookupIfsc(request));
    }
}
