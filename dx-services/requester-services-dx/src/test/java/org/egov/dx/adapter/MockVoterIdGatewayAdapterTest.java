package org.egov.dx.adapter;

import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationResponse;
import org.egov.dx.adapter.vendor.voterid.impl.MockVoterIdGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.VoterIdConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link MockVoterIdGatewayAdapter}.
 */
class MockVoterIdGatewayAdapterTest {

    private Configurations configurations;
    private MockVoterIdGatewayAdapter adapter;

    @BeforeEach
    void setUp() {
        configurations = mock(Configurations.class);
        when(configurations.getVoterIdVerificationMockRecordsPath()).thenReturn("mock/voterid-mock-records.json");
        adapter = new MockVoterIdGatewayAdapter(configurations);
        adapter.init();
    }

    /** Verifies initialization fails fast when mock records resource path is unconfigured. */
    @Test
    void testInit_MissingConfiguredMockPath_ThrowsIllegalStateException() {
        Configurations badConfig = mock(Configurations.class);
        when(badConfig.getVoterIdVerificationMockRecordsPath()).thenReturn(null);
        MockVoterIdGatewayAdapter unconfigured = new MockVoterIdGatewayAdapter(badConfig);

        IllegalStateException ex = assertThrows(IllegalStateException.class, unconfigured::init);
        assertEquals(VoterIdConstants.MSG_MOCK_PATH_MISSING, ex.getMessage());
    }

    /** Verifies initialization fails fast when configured mock records resource does not exist. */
    @Test
    void testInit_MissingMockResource_ThrowsIllegalStateException() {
        Configurations badConfig = mock(Configurations.class);
        when(badConfig.getVoterIdVerificationMockRecordsPath()).thenReturn("mock/does-not-exist.json");
        MockVoterIdGatewayAdapter missingResource = new MockVoterIdGatewayAdapter(badConfig);

        IllegalStateException ex = assertThrows(IllegalStateException.class, missingResource::init);
        assertTrue(ex.getMessage().contains("mock/does-not-exist.json"));
    }

    /** Verifies mock adapter metadata reports isMock=true and source=MOCK. */
    @Test
    void testAdapterMetadata() {
        assertTrue(adapter.isMock());
        assertEquals(VoterIdConstants.SOURCE_MOCK, adapter.source());
    }

    /** Verifies active curated record lookup returns full elector profile. */
    @Test
    void testVerifyVoterId_ExistingActiveRecord() {
        VendorVoterIdVerificationResponse response = adapter.verifyVoterId(
                VendorVoterIdVerificationRequest.builder().epicNumber("ABC1234567").build());

        assertNotNull(response);
        assertEquals(VoterIdConstants.VENDOR_STATUS_CODE_SUCCESS, response.getStatusCode());
        assertNotNull(response.getData());
        assertEquals("AARAV SHARMA", response.getData().getFullName());
        assertEquals(VoterIdConstants.STATUS_ACTIVE, response.getData().getStatus());
        assertEquals("Punjab", response.getData().getState());
    }

    /** Verifies deleted curated record preserves Deleted status. */
    @Test
    void testVerifyVoterId_DeletedRecord() {
        VendorVoterIdVerificationResponse response = adapter.verifyVoterId(
                VendorVoterIdVerificationRequest.builder().epicNumber("DEL9999999").build());

        assertNotNull(response);
        assertNotNull(response.getData());
        assertEquals(VoterIdConstants.STATUS_DELETED, response.getData().getStatus());
    }

    /** Verifies unlisted valid-format EPIC returns RECORD_NOT_FOUND without synthetic fallback. */
    @Test
    void testVerifyVoterId_UnlistedRecord_ReturnsNotFound() {
        VendorVoterIdVerificationResponse response = adapter.verifyVoterId(
                VendorVoterIdVerificationRequest.builder().epicNumber("XYZ7654321").build());

        assertNotNull(response);
        assertEquals(VoterIdConstants.VENDOR_STATUS_CODE_FAILURE, response.getStatusCode());
        assertNotNull(response.getError());
        assertEquals(VoterIdConstants.ERR_CODE_RECORD_NOT_FOUND, response.getError().getErrorCode());
    }

    /** Verifies records from the 100-entry expanded mock dataset resolve accurately. */
    @Test
    void testVerifyVoterId_ExpandedMockDatasetRecords() {
        VendorVoterIdVerificationResponse activePunjab = adapter.verifyVoterId(
                VendorVoterIdVerificationRequest.builder().epicNumber("PBJ1000001").build());
        assertNotNull(activePunjab.getData());
        assertEquals(VoterIdConstants.STATUS_ACTIVE, activePunjab.getData().getStatus());
        assertEquals("VIKRAM KULKARNI", activePunjab.getData().getFullName());

        VendorVoterIdVerificationResponse activeMp = adapter.verifyVoterId(
                VendorVoterIdVerificationRequest.builder().epicNumber("MPB1000095").build());
        assertNotNull(activeMp.getData());
        assertEquals(VoterIdConstants.STATUS_ACTIVE, activeMp.getData().getStatus());
        assertEquals("Madhya Pradesh", activeMp.getData().getState());

        VendorVoterIdVerificationResponse deletedHr = adapter.verifyVoterId(
                VendorVoterIdVerificationRequest.builder().epicNumber("HRG1000096").build());
        assertNotNull(deletedHr.getData());
        assertEquals(VoterIdConstants.STATUS_DELETED, deletedHr.getData().getStatus());
    }
}
