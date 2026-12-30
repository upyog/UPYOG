package org.egov.dx.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.dx.adapter.vendor.dto.VendorIfscResponse;
import org.egov.dx.adapter.vendor.ifsc.IfscGatewayAdapter;
import org.egov.dx.service.IfscLookupService;
import org.egov.dx.util.IfscConstants;
import org.egov.dx.util.IfscUtils;
import org.egov.dx.validator.IfscVerificationValidator;
import org.egov.dx.web.models.IfscDetails;
import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.dx.web.models.IfscLookupResponse;
import org.egov.dx.web.models.ResponseInfoFactory;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Implementation of {@link IfscLookupService} orchestrating request validation,
 * gateway lookup, and full bank branch detail mapping.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Service
@Slf4j
public class IfscLookupServiceImpl implements IfscLookupService {

    private final IfscGatewayAdapter gatewayAdapter;
    private final IfscVerificationValidator validator;

    /**
     * Constructor injection satisfying Dependency Inversion Principle (DIP).
     *
     * @param gatewayAdapter active IFSC gateway adapter
     * @param validator component handling IFSC format validation
     */
    @Autowired
    public IfscLookupServiceImpl(IfscGatewayAdapter gatewayAdapter,
                                 IfscVerificationValidator validator) {
        this.gatewayAdapter = gatewayAdapter;
        this.validator = validator;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IfscLookupResponse lookupIfsc(IfscLookupRequest request) {
        validator.validateIfscRequest(request);

        String normalizedIfsc = IfscUtils.normalizeIfsc(request.getIfsc());
        log.info("Processing IFSC lookup for IFSC: {}", normalizedIfsc);

        VendorIfscResponse vendorRes = gatewayAdapter.lookupIfsc(normalizedIfsc);
        if (vendorRes == null) {
            log.error("IFSC gateway returned null response for IFSC: {}", normalizedIfsc);
            throw new CustomException(IfscConstants.ERR_CODE_GATEWAY_ERROR, IfscConstants.MSG_GATEWAY_ERROR);
        }

        if (StringUtils.isNotBlank(vendorRes.getErrorCode())) {
            log.warn("IFSC lookup returned error for IFSC {}: {} - {}",
                    normalizedIfsc, vendorRes.getErrorCode(), vendorRes.getErrorMessage());
            ResponseInfo responseInfo = ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), false);
            return IfscLookupResponse.builder()
                    .responseInfo(responseInfo)
                    .isValid(false)
                    .isVerified(false)
                    .status(IfscConstants.STATUS_INVALID)
                    .message(vendorRes.getErrorMessage())
                    .ifsc(normalizedIfsc)
                    .source(gatewayAdapter.source())
                    .isMock(gatewayAdapter.isMock())
                    .errorDetails(IfscLookupResponse.IfscErrorDetails.builder()
                            .errorCode(vendorRes.getErrorCode())
                            .errorMessage(vendorRes.getErrorMessage())
                            .build())
                    .build();
        }

        if (StringUtils.isBlank(vendorRes.getBank()) || StringUtils.isBlank(vendorRes.getBranch())) {
            log.error("IFSC gateway returned incomplete response (missing bank or branch) for IFSC: {}", normalizedIfsc);
            throw new CustomException(IfscConstants.ERR_CODE_GATEWAY_ERROR, IfscConstants.MSG_GATEWAY_ERROR);
        }

        IfscDetails bankDetails = mapToIfscDetails(vendorRes, normalizedIfsc);
        ResponseInfo responseInfo = ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true);

        return IfscLookupResponse.builder()
                .responseInfo(responseInfo)
                .isValid(true)
                .isVerified(true)
                .status(IfscConstants.STATUS_VALID)
                .message(IfscConstants.MSG_VALID_IFSC)
                .ifsc(normalizedIfsc)
                .source(gatewayAdapter.source())
                .isMock(gatewayAdapter.isMock())
                .bankDetails(bankDetails)
                .build();
    }

    /**
     * Maps upstream Razorpay / RBI IFSC payload fields into domain {@link IfscDetails}.
     *
     * @param vendorRes upstream IFSC response DTO
     * @param normalizedIfsc fallback normalized 11-character IFSC code
     * @return fully populated {@link IfscDetails}
     */
    private IfscDetails mapToIfscDetails(VendorIfscResponse vendorRes, String normalizedIfsc) {
        String effectiveIfsc = StringUtils.isNotBlank(vendorRes.getIfsc()) ? vendorRes.getIfsc() : normalizedIfsc;
        String effectiveBankCode = StringUtils.isNotBlank(vendorRes.getBankCode())
                ? vendorRes.getBankCode()
                : IfscUtils.extractBankCode(effectiveIfsc);

        return IfscDetails.builder()
                .ifsc(effectiveIfsc)
                .bank(vendorRes.getBank())
                .bankCode(effectiveBankCode)
                .branch(vendorRes.getBranch())
                .address(vendorRes.getAddress())
                .city(vendorRes.getCity())
                .district(vendorRes.getDistrict())
                .state(vendorRes.getState())
                .centre(vendorRes.getCentre())
                .micr(vendorRes.getMicr())
                .contact(vendorRes.getContact())
                .upi(vendorRes.getUpi())
                .rtgs(vendorRes.getRtgs())
                .neft(vendorRes.getNeft())
                .imps(vendorRes.getImps())
                .swift(vendorRes.getSwift())
                .iso3166(vendorRes.getIso3166())
                .build();
    }
}
