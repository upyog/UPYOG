package org.egov.dx.adapter.vendor.voterid.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationResponse;
import org.egov.dx.adapter.vendor.voterid.VoterIdGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.util.VoterIdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mock implementation of {@link VoterIdGatewayAdapter} providing curated ECI Voter ID responses
 * from a configured classpath JSON dataset.
 *
 * <p>Activated when {@code voterid.verification.mock.enabled=true}.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Component
@ConditionalOnProperty(name = "voterid.verification.mock.enabled", havingValue = "true", matchIfMissing = false)
@Slf4j
public class MockVoterIdGatewayAdapter implements VoterIdGatewayAdapter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final Configurations configurations;
    private final Map<String, VendorVoterIdVerificationResponse.VoterData> mockRecordMap = new ConcurrentHashMap<>();

    /**
     * Constructs {@link MockVoterIdGatewayAdapter} with injected application configurations.
     *
     * @param configurations centralized application configurations
     */
    @Autowired
    public MockVoterIdGatewayAdapter(Configurations configurations) {
        this.configurations = configurations;
    }

    /**
     * Initializes the mock adapter and eagerly loads curated mock Voter ID records.
     */
    @PostConstruct
    public void init() {
        log.warn("[SECURITY-WARNING] MockVoterIdGatewayAdapter is ACTIVE. Mock Voter ID verification must NOT be enabled in production environments!");
        loadMockRecords();
    }

    /**
     * Reads curated Voter ID mock records from the configured classpath JSON file into memory.
     */
    private void loadMockRecords() {
        String mockRecordsPath = (configurations != null)
                ? configurations.getVoterIdVerificationMockRecordsPath()
                : null;

        if (StringUtils.isBlank(mockRecordsPath)) {
            log.error("[MOCK-VOTERID-ADAPTER] {}", VoterIdConstants.MSG_MOCK_PATH_MISSING);
            throw new IllegalStateException(VoterIdConstants.MSG_MOCK_PATH_MISSING);
        }

        ClassPathResource resource = new ClassPathResource(mockRecordsPath);
        if (!resource.exists()) {
            log.error("[MOCK-VOTERID-ADAPTER] Mock Voter ID records resource not found at configured path: {}", mockRecordsPath);
            throw new IllegalStateException(VoterIdConstants.MSG_MOCK_RESOURCE_NOT_FOUND_PREFIX + mockRecordsPath);
        }

        try (InputStream is = resource.getInputStream()) {
            List<VendorVoterIdVerificationResponse.VoterData> records = OBJECT_MAPPER.readValue(
                    is, new TypeReference<List<VendorVoterIdVerificationResponse.VoterData>>() {});
            populateRecords(records, mockRecordsPath);
        } catch (IOException e) {
            log.error("[MOCK-VOTERID-ADAPTER] Failed to load mock Voter ID records: {}", e.getMessage(), e);
            throw new IllegalStateException(VoterIdConstants.MSG_MOCK_LOAD_FAILED, e);
        }
    }

    /**
     * Indexes deserialized mock elector records by normalized uppercase EPIC number.
     *
     * @param records list of mock elector records loaded from JSON
     * @param mockRecordsPath resource path logged for diagnostics
     */
    private void populateRecords(List<VendorVoterIdVerificationResponse.VoterData> records, String mockRecordsPath) {
        if (records != null) {
            for (VendorVoterIdVerificationResponse.VoterData data : records) {
                if (StringUtils.isNotBlank(data.getEpicNumber())) {
                    mockRecordMap.put(data.getEpicNumber().trim().toUpperCase(), data);
                }
            }
            log.info("[MOCK-VOTERID-ADAPTER] Loaded {} mock Voter ID records from {}",
                    mockRecordMap.size(), mockRecordsPath);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public VendorVoterIdVerificationResponse verifyVoterId(VendorVoterIdVerificationRequest request) {
        String normalizedEpic = request != null ? VoterIdUtils.normalizeVoterId(request.getEpicNumber()) : null;
        String maskedEpic = VoterIdUtils.maskVoterId(normalizedEpic);

        log.info("[MOCK-VOTERID-ADAPTER] Executing simulated Voter ID verification for masked EPIC: {}", maskedEpic);

        if (normalizedEpic != null) {
            VendorVoterIdVerificationResponse.VoterData existing = mockRecordMap.get(normalizedEpic);
            if (existing != null) {
                return VendorVoterIdVerificationResponse.builder()
                        .statusCode(VoterIdConstants.VENDOR_STATUS_CODE_SUCCESS)
                        .statusDesc(VoterIdConstants.STATUS_SUCCESS)
                        .data(existing)
                        .build();
            }
        }

        if (VoterIdUtils.isValidVoterId(normalizedEpic)) {
            return VendorVoterIdVerificationResponse.builder()
                    .statusCode(VoterIdConstants.VENDOR_STATUS_CODE_FAILURE)
                    .statusDesc(VoterIdConstants.STATUS_FAILURE)
                    .error(VendorVoterIdVerificationResponse.VendorError.builder()
                            .errorCode(VoterIdConstants.ERR_CODE_RECORD_NOT_FOUND)
                            .message(VoterIdConstants.MSG_RECORD_NOT_FOUND)
                            .build())
                    .build();
        }

        return VendorVoterIdVerificationResponse.builder()
                .statusCode(VoterIdConstants.VENDOR_STATUS_CODE_FAILURE)
                .statusDesc(VoterIdConstants.STATUS_FAILURE)
                .error(VendorVoterIdVerificationResponse.VendorError.builder()
                        .errorCode(VoterIdConstants.ERR_CODE_INVALID_FORMAT)
                        .message(VoterIdConstants.MSG_INVALID_FORMAT)
                        .build())
                .build();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isMock() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String source() {
        return VoterIdConstants.SOURCE_MOCK;
    }
}
