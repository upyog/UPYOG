package org.egov.dx.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationResponse;
import org.egov.dx.adapter.vendor.voterid.VoterIdGatewayAdapter;
import org.egov.dx.service.TenantVerificationConfigService;
import org.egov.dx.service.VoterIdVerificationService;
import org.egov.dx.util.Configurations;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.util.VoterIdUtils;
import org.egov.dx.validator.VoterIdVerificationValidator;
import org.egov.dx.web.models.ResponseInfoFactory;
import org.egov.dx.web.models.VoterIdDetails;
import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.dx.web.models.VoterIdVerificationResponse;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Implementation of {@link VoterIdVerificationService} orchestrating validation, optional MDMS governance,
 * gateway dispatch, and domain response mapping for Voter ID verification.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Service
@Slf4j
public class VoterIdVerificationServiceImpl implements VoterIdVerificationService {

    private final VoterIdGatewayAdapter gatewayAdapter;
    private final VoterIdVerificationValidator validator;
    private final TenantVerificationConfigService tenantConfigService;
    private final Configurations configurations;

    /**
     * Constructor injection satisfying Dependency Inversion Principle (DIP).
     *
     * @param gatewayAdapter active vendor or mock Voter ID gateway adapter
     * @param validator component handling request validation
     * @param tenantConfigService component checking tenant-level MDMS enablement
     * @param configurations centralized application configurations
     */
    @Autowired
    public VoterIdVerificationServiceImpl(VoterIdGatewayAdapter gatewayAdapter,
                                          VoterIdVerificationValidator validator,
                                          TenantVerificationConfigService tenantConfigService,
                                          Configurations configurations) {
        this.gatewayAdapter = gatewayAdapter;
        this.validator = validator;
        this.tenantConfigService = tenantConfigService;
        this.configurations = configurations;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public VoterIdVerificationResponse verifyVoterId(VoterIdVerificationRequest request) {
        validator.validateVoterIdRequest(request);

        if (configurations != null && Boolean.TRUE.equals(configurations.getVoterIdVerificationMdmsEnabled())) {
            if (!tenantConfigService.isVerificationEnabled(
                    request.getRequestInfo(), request.getTenantId(), VoterIdConstants.MDMS_SERVICE_VOTER_ID)) {
                log.warn("Voter ID verification is not enabled in MDMS for tenant: {}", request.getTenantId());
                throw new CustomException(VoterIdConstants.ERR_CODE_TENANT_DISABLED,
                        String.format(VoterIdConstants.MSG_TENANT_DISABLED_FORMAT, request.getTenantId()));
            }
        }

        String normalizedEpic = VoterIdUtils.normalizeVoterId(request.getEpicNumber());
        String maskedEpic = VoterIdUtils.maskVoterId(normalizedEpic);

        log.info("Processing Voter ID verification for masked EPIC: {}, tenantId: {}",
                maskedEpic, request.getTenantId());

        VendorVoterIdVerificationRequest vendorReq = VendorVoterIdVerificationRequest.builder()
                .epicNumber(normalizedEpic)
                .fullName(StringUtils.trimToNull(request.getFullName()))
                .state(StringUtils.trimToNull(request.getState()))
                .build();

        VendorVoterIdVerificationResponse vendorRes = gatewayAdapter.verifyVoterId(vendorReq);
        if (vendorRes == null) {
            log.error("Voter ID gateway returned null response for masked EPIC: {}", maskedEpic);
            throw new CustomException(VoterIdConstants.ERR_CODE_GATEWAY_ERROR, VoterIdConstants.MSG_GATEWAY_ERROR);
        }

        boolean isMock = gatewayAdapter.isMock();
        String source = gatewayAdapter.source();

        if (vendorRes.getError() != null) {
            log.warn("Voter ID gateway returned error for masked EPIC {}: {} - {}",
                    maskedEpic, vendorRes.getError().getErrorCode(), vendorRes.getError().getMessage());
            ResponseInfo responseInfo = ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), false);
            return VoterIdVerificationResponse.builder()
                    .responseInfo(responseInfo)
                    .isVerified(false)
                    .isValid(false)
                    .status(VoterIdConstants.STATUS_INVALID)
                    .message(vendorRes.getError().getMessage())
                    .maskedEpicNumber(maskedEpic)
                    .source(source)
                    .isMock(isMock)
                    .errorDetails(VoterIdVerificationResponse.VoterIdErrorDetails.builder()
                            .errorCode(vendorRes.getError().getErrorCode())
                            .errorMessage(vendorRes.getError().getMessage())
                            .build())
                    .build();
        }

        VendorVoterIdVerificationResponse.VoterData vData = vendorRes.getData();
        boolean isVerified = vData != null && VoterIdConstants.STATUS_ACTIVE.equalsIgnoreCase(vData.getStatus());

        Boolean nameMatch = null;
        if (vData != null && StringUtils.isNotBlank(request.getFullName()) && StringUtils.isNotBlank(vData.getFullName())) {
            nameMatch = normalizeName(request.getFullName()).equals(normalizeName(vData.getFullName()));
        }

        VoterIdDetails details = mapToVoterDetails(vData, maskedEpic, nameMatch);
        ResponseInfo responseInfo = ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), isVerified);

        return VoterIdVerificationResponse.builder()
                .responseInfo(responseInfo)
                .isVerified(isVerified)
                .isValid(isVerified)
                .status(isVerified ? VoterIdConstants.STATUS_VALID : VoterIdConstants.STATUS_INVALID)
                .message(isVerified ? VoterIdConstants.MSG_VALID_VOTER_ID : VoterIdConstants.MSG_INVALID_VOTER_ID)
                .maskedEpicNumber(maskedEpic)
                .source(source)
                .isMock(isMock)
                .voterDetails(details)
                .build();
    }

    /**
     * Maps raw vendor elector data into the domain {@link VoterIdDetails} representation.
     *
     * @param vData raw vendor elector payload
     * @param maskedEpic masked EPIC representation for UI display
     * @param nameMatch optional name-comparison result when {@code fullName} was provided
     * @return mapped domain {@link VoterIdDetails}, or {@code null} when vendor data is null
     */
    private VoterIdDetails mapToVoterDetails(VendorVoterIdVerificationResponse.VoterData vData,
                                             String maskedEpic,
                                             Boolean nameMatch) {
        if (vData == null) {
            return null;
        }
        return VoterIdDetails.builder()
                .maskedEpicNumber(maskedEpic)
                .status(vData.getStatus())
                .fullName(vData.getFullName())
                .relativeName(vData.getRelativeName())
                .relationType(vData.getRelationType())
                .gender(vData.getGender())
                .age(vData.getAge())
                .state(vData.getState())
                .district(vData.getDistrict())
                .assemblyConstituency(vData.getAssemblyConstituency())
                .parliamentaryConstituency(vData.getParliamentaryConstituency())
                .pollingStation(vData.getPollingStation())
                .partNumber(vData.getPartNumber())
                .partName(vData.getPartName())
                .nameMatch(nameMatch)
                .build();
    }

    /**
     * Normalizes elector names by collapsing extra whitespace and converting to uppercase.
     *
     * @param name raw elector name
     * @return normalized uppercase name string
     */
    private String normalizeName(String name) {
        return name.trim().replaceAll(VoterIdConstants.MULTI_WHITESPACE_REGEX, VoterIdConstants.SINGLE_SPACE).toUpperCase();
    }
}
