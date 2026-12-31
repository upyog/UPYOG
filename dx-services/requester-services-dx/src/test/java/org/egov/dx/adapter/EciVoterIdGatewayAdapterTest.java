package org.egov.dx.adapter;

import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.voterid.impl.EciVoterIdGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.VoterIdConstants;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EciVoterIdGatewayAdapter} configuration validation guards.
 */
class EciVoterIdGatewayAdapterTest {

    /** Verifies missing connect timeout rejects adapter construction. */
    @Test
    void testConstructor_MissingConnectTimeout_ThrowsIllegalStateException() {
        Configurations config = mock(Configurations.class);
        when(config.getVoterIdVerificationConnectTimeout()).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new EciVoterIdGatewayAdapter(config));
        assertEquals(VoterIdConstants.MSG_CONNECT_TIMEOUT_MISSING, ex.getMessage());
    }

    /** Verifies blank base URL rejects adapter construction. */
    @Test
    void testConstructor_MissingBaseUrl_ThrowsIllegalStateException() {
        Configurations config = mock(Configurations.class);
        when(config.getVoterIdVerificationConnectTimeout()).thenReturn(5000);
        when(config.getVoterIdVerificationReadTimeout()).thenReturn(10000);
        when(config.getVoterIdVerificationBaseUrl()).thenReturn("");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new EciVoterIdGatewayAdapter(config));
        assertEquals(VoterIdConstants.MSG_BASE_URL_MISSING, ex.getMessage());
    }

    /** Verifies missing API key rejects live gateway calls and checks adapter metadata. */
    @Test
    void testVerifyVoterId_MissingApiKey_ThrowsCustomException() {
        Configurations config = mock(Configurations.class);
        when(config.getVoterIdVerificationConnectTimeout()).thenReturn(5000);
        when(config.getVoterIdVerificationReadTimeout()).thenReturn(10000);
        when(config.getVoterIdVerificationBaseUrl()).thenReturn("https://api.sandbox.co.in/");
        when(config.getVoterIdVerificationPath()).thenReturn("kyc/voter-id/verify");
        when(config.getVoterIdVerificationApiKey()).thenReturn("");

        EciVoterIdGatewayAdapter adapter = new EciVoterIdGatewayAdapter(config);
        assertFalse(adapter.isMock());
        assertEquals(VoterIdConstants.SOURCE_LIVE_ECI, adapter.source());

        CustomException ce = assertThrows(CustomException.class,
                () -> adapter.verifyVoterId(VendorVoterIdVerificationRequest.builder().epicNumber("ABC1234567").build()));
        assertEquals(VoterIdConstants.ERR_CODE_INVALID_REQUEST, ce.getCode());
    }
}
