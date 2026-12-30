package org.egov.dx.adapter;

import org.egov.dx.adapter.vendor.ifsc.impl.RazorpayIfscGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.IfscConstants;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link RazorpayIfscGatewayAdapter} configuration validation guards.
 */
class RazorpayIfscGatewayAdapterTest {

    /** Verifies missing connect timeout rejects adapter construction. */
    @Test
    void testConstructor_MissingConnectTimeout_ThrowsIllegalStateException() {
        Configurations config = mock(Configurations.class);
        when(config.getIfscVerificationConnectTimeout()).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new RazorpayIfscGatewayAdapter(config));
        assertEquals(IfscConstants.MSG_CONNECT_TIMEOUT_MISSING, ex.getMessage());
    }

    /** Verifies blank base URL rejects adapter construction. */
    @Test
    void testConstructor_MissingBaseUrl_ThrowsIllegalStateException() {
        Configurations config = mock(Configurations.class);
        when(config.getIfscVerificationConnectTimeout()).thenReturn(5000);
        when(config.getIfscVerificationReadTimeout()).thenReturn(10000);
        when(config.getIfscVerificationBaseUrl()).thenReturn("");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new RazorpayIfscGatewayAdapter(config));
        assertEquals(IfscConstants.MSG_BASE_URL_MISSING, ex.getMessage());
    }

    /** Verifies missing URI path rejects live lookup invocation and checks adapter metadata. */
    @Test
    void testLookupIfsc_MissingPath_ThrowsCustomException() {
        Configurations config = mock(Configurations.class);
        when(config.getIfscVerificationConnectTimeout()).thenReturn(5000);
        when(config.getIfscVerificationReadTimeout()).thenReturn(10000);
        when(config.getIfscVerificationBaseUrl()).thenReturn("https://ifsc.razorpay.com/");
        when(config.getIfscVerificationPath()).thenReturn(null);

        RazorpayIfscGatewayAdapter adapter = new RazorpayIfscGatewayAdapter(config);
        assertFalse(adapter.isMock());
        assertEquals(IfscConstants.SOURCE_LIVE_RAZORPAY, adapter.source());

        CustomException ce = assertThrows(CustomException.class, () -> adapter.lookupIfsc("SBIN0000691"));
        assertEquals(IfscConstants.ERR_CODE_INVALID_REQUEST, ce.getCode());
    }
}
