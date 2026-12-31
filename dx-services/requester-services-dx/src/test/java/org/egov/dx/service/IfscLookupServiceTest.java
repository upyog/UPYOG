package org.egov.dx.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.dx.adapter.vendor.dto.VendorIfscResponse;
import org.egov.dx.adapter.vendor.ifsc.IfscGatewayAdapter;
import org.egov.dx.service.impl.IfscLookupServiceImpl;
import org.egov.dx.util.IfscConstants;
import org.egov.dx.validator.IfscVerificationValidator;
import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.dx.web.models.IfscLookupResponse;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link IfscLookupServiceImpl}.
 */
class IfscLookupServiceTest {

    private IfscGatewayAdapter gatewayAdapter;
    private IfscVerificationValidator validator;
    private IfscLookupService service;

    @BeforeEach
    void setUp() {
        gatewayAdapter = mock(IfscGatewayAdapter.class);
        when(gatewayAdapter.isMock()).thenReturn(false);
        when(gatewayAdapter.source()).thenReturn(IfscConstants.SOURCE_LIVE_RAZORPAY);
        validator = mock(IfscVerificationValidator.class);
        service = new IfscLookupServiceImpl(gatewayAdapter, validator);
    }

    /** Verifies successful IFSC lookup populates complete bank and branch details. */
    @Test
    void testLookupIfsc_SuccessReturnsAllBankDetails() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("sbin0000691")
                .build();

        VendorIfscResponse vendorRes = VendorIfscResponse.builder()
                .ifsc("SBIN0000691")
                .bank("State Bank of India")
                .bankCode("SBIN")
                .branch("New Delhi Main Branch")
                .address("11, SANSAD MARG, NEW DELHI - 110001")
                .city("NEW DELHI")
                .district("NEW DELHI")
                .state("DELHI")
                .centre("NEW DELHI")
                .micr("110002087")
                .contact("+911123374390")
                .upi(true)
                .rtgs(true)
                .neft(true)
                .imps(true)
                .swift("SBININBB104")
                .iso3166("IN-DL")
                .build();

        when(gatewayAdapter.lookupIfsc("SBIN0000691")).thenReturn(vendorRes);

        IfscLookupResponse response = service.lookupIfsc(request);

        assertNotNull(response);
        assertTrue(response.getIsValid());
        assertTrue(response.getIsVerified());
        assertEquals(IfscConstants.STATUS_VALID, response.getStatus());
        assertEquals(IfscConstants.SOURCE_LIVE_RAZORPAY, response.getSource());
        assertEquals(Boolean.FALSE, response.getIsMock());
        assertEquals("SBIN0000691", response.getIfsc());
        assertNotNull(response.getBankDetails());
        assertEquals("State Bank of India", response.getBankDetails().getBank());
        assertEquals("New Delhi Main Branch", response.getBankDetails().getBranch());
        assertEquals("110002087", response.getBankDetails().getMicr());
        assertEquals(Boolean.TRUE, response.getBankDetails().getUpi());
        assertEquals(Boolean.TRUE, response.getBankDetails().getRtgs());
        assertEquals(Boolean.TRUE, response.getBankDetails().getNeft());
        assertEquals(Boolean.TRUE, response.getBankDetails().getImps());
        assertEquals("SBININBB104", response.getBankDetails().getSwift());
        assertEquals("IN-DL", response.getBankDetails().getIso3166());
    }

    /** Verifies missing IFSC directory entry returns INVALID response with errorDetails. */
    @Test
    void testLookupIfsc_NotFoundReturnsInvalid() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("SBIN0999999")
                .build();

        VendorIfscResponse vendorRes = VendorIfscResponse.builder()
                .ifsc("SBIN0999999")
                .errorCode(IfscConstants.ERR_CODE_RECORD_NOT_FOUND)
                .errorMessage(IfscConstants.MSG_RECORD_NOT_FOUND)
                .build();

        when(gatewayAdapter.lookupIfsc("SBIN0999999")).thenReturn(vendorRes);

        IfscLookupResponse response = service.lookupIfsc(request);

        assertNotNull(response);
        assertFalse(response.getIsValid());
        assertFalse(response.getIsVerified());
        assertEquals(IfscConstants.STATUS_INVALID, response.getStatus());
        assertNotNull(response.getErrorDetails());
        assertEquals(IfscConstants.ERR_CODE_RECORD_NOT_FOUND, response.getErrorDetails().getErrorCode());
    }

    /** Verifies an empty 200 payload (missing bank and branch) throws IFSC_GATEWAY_ERROR. */
    @Test
    void testLookupIfsc_EmptyResponse_ThrowsGatewayError() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("SBIN0000691")
                .build();

        when(gatewayAdapter.lookupIfsc("SBIN0000691")).thenReturn(new VendorIfscResponse());

        CustomException ex = assertThrows(CustomException.class, () -> service.lookupIfsc(request));
        assertEquals(IfscConstants.ERR_CODE_GATEWAY_ERROR, ex.getCode());
        assertEquals(IfscConstants.MSG_GATEWAY_ERROR, ex.getMessage());
    }

    /** Verifies partial 200 payload missing branch throws IFSC_GATEWAY_ERROR. */
    @Test
    void testLookupIfsc_MissingBranch_ThrowsGatewayError() {
        IfscLookupRequest request = IfscLookupRequest.builder()
                .requestInfo(new RequestInfo())
                .ifsc("SBIN0000691")
                .build();

        when(gatewayAdapter.lookupIfsc("SBIN0000691")).thenReturn(
                VendorIfscResponse.builder()
                        .ifsc("SBIN0000691")
                        .bank("State Bank of India")
                        .build());

        CustomException ex = assertThrows(CustomException.class, () -> service.lookupIfsc(request));
        assertEquals(IfscConstants.ERR_CODE_GATEWAY_ERROR, ex.getCode());
        assertEquals(IfscConstants.MSG_GATEWAY_ERROR, ex.getMessage());
    }
}
