package org.egov.dx.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationResponse;
import org.egov.dx.adapter.vendor.voterid.VoterIdGatewayAdapter;
import org.egov.dx.service.impl.VoterIdVerificationServiceImpl;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.validator.VoterIdVerificationValidator;
import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.dx.web.models.VoterIdVerificationResponse;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link VoterIdVerificationServiceImpl}.
 */
class VoterIdVerificationServiceTest {

    private VoterIdGatewayAdapter gatewayAdapter;
    private VoterIdVerificationValidator validator;
    private TenantVerificationConfigService tenantConfigService;
    private Configurations configurations;
    private VoterIdVerificationService service;

    @BeforeEach
    void setUp() {
        gatewayAdapter = mock(VoterIdGatewayAdapter.class);
        when(gatewayAdapter.isMock()).thenReturn(true);
        when(gatewayAdapter.source()).thenReturn(VoterIdConstants.SOURCE_MOCK);
        validator = mock(VoterIdVerificationValidator.class);
        tenantConfigService = mock(TenantVerificationConfigService.class);
        configurations = mock(Configurations.class);
        when(configurations.getVoterIdVerificationMdmsEnabled()).thenReturn(false);
        service = new VoterIdVerificationServiceImpl(gatewayAdapter, validator, tenantConfigService, configurations);
    }

    /** Verifies active Voter ID returns isVerified=true, masked EPIC, and matching electoral details. */
    @Test
    void testVerifyVoterId_ActiveSuccess() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("abc1234567")
                .fullName("Aarav Sharma")
                .tenantId("pg.citya")
                .build();

        VendorVoterIdVerificationResponse vendorRes = VendorVoterIdVerificationResponse.builder()
                .statusCode(VoterIdConstants.VENDOR_STATUS_CODE_SUCCESS)
                .statusDesc(VoterIdConstants.STATUS_SUCCESS)
                .data(VendorVoterIdVerificationResponse.VoterData.builder()
                        .epicNumber("ABC1234567")
                        .status(VoterIdConstants.STATUS_ACTIVE)
                        .fullName("AARAV SHARMA")
                        .state("Punjab")
                        .district("Amritsar")
                        .assemblyConstituency("Amritsar Central")
                        .build())
                .build();

        when(gatewayAdapter.verifyVoterId(any(VendorVoterIdVerificationRequest.class))).thenReturn(vendorRes);

        VoterIdVerificationResponse response = service.verifyVoterId(request);

        assertNotNull(response);
        assertTrue(response.getIsVerified());
        assertTrue(response.getIsValid());
        assertEquals(VoterIdConstants.STATUS_VALID, response.getStatus());
        assertEquals(VoterIdConstants.SOURCE_MOCK, response.getSource());
        assertEquals(Boolean.TRUE, response.getIsMock());
        assertEquals("ABC****567", response.getMaskedEpicNumber());
        assertNotNull(response.getVoterDetails());
        assertEquals("ABC****567", response.getVoterDetails().getMaskedEpicNumber());
        assertEquals(Boolean.TRUE, response.getVoterDetails().getNameMatch());
        assertEquals("Punjab", response.getVoterDetails().getState());
    }

    /** Verifies upstream vendor error maps cleanly to INVALID response with errorDetails. */
    @Test
    void testVerifyVoterId_VendorError_ReturnsInvalid() {
        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("XYZ9999999")
                .build();

        VendorVoterIdVerificationResponse vendorRes = VendorVoterIdVerificationResponse.builder()
                .statusCode(VoterIdConstants.VENDOR_STATUS_CODE_FAILURE)
                .statusDesc(VoterIdConstants.STATUS_FAILURE)
                .error(VendorVoterIdVerificationResponse.VendorError.builder()
                        .errorCode(VoterIdConstants.ERR_CODE_RECORD_NOT_FOUND)
                        .message(VoterIdConstants.MSG_RECORD_NOT_FOUND)
                        .build())
                .build();

        when(gatewayAdapter.verifyVoterId(any(VendorVoterIdVerificationRequest.class))).thenReturn(vendorRes);

        VoterIdVerificationResponse response = service.verifyVoterId(request);

        assertNotNull(response);
        assertFalse(response.getIsVerified());
        assertFalse(response.getIsValid());
        assertEquals(VoterIdConstants.STATUS_INVALID, response.getStatus());
        assertNotNull(response.getErrorDetails());
        assertEquals(VoterIdConstants.ERR_CODE_RECORD_NOT_FOUND, response.getErrorDetails().getErrorCode());
    }

    /** Verifies MDMS disabled guard throws VERIFICATION_DISABLED_FOR_TENANT when MDMS enforcement is enabled. */
    @Test
    void testVerifyVoterId_MdmsEnabledAndDisabledForTenant_ThrowsCustomException() {
        when(configurations.getVoterIdVerificationMdmsEnabled()).thenReturn(true);
        when(tenantConfigService.isVerificationEnabled(any(), eq("pg.disabled"), eq(VoterIdConstants.MDMS_SERVICE_VOTER_ID)))
                .thenReturn(false);

        VoterIdVerificationRequest request = VoterIdVerificationRequest.builder()
                .requestInfo(new RequestInfo())
                .epicNumber("ABC1234567")
                .tenantId("pg.disabled")
                .build();

        CustomException ce = assertThrows(CustomException.class, () -> service.verifyVoterId(request));
        assertEquals(VoterIdConstants.ERR_CODE_TENANT_DISABLED, ce.getCode());
        verify(gatewayAdapter, never()).verifyVoterId(any());
    }
}
