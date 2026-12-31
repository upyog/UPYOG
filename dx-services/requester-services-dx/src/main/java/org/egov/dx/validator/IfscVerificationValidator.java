package org.egov.dx.validator;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.dx.util.IfscConstants;
import org.egov.dx.util.IfscUtils;
import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Component;

/**
 * Dedicated validator responsible for input sanity and RBI format validation of IFSC lookup requests.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Component
@Slf4j
public class IfscVerificationValidator {

    /**
     * Validates incoming {@link IfscLookupRequest}.
     *
     * @param request the IFSC lookup request
     * @throws CustomException if request, RequestInfo, or IFSC format is invalid
     */
    public void validateIfscRequest(IfscLookupRequest request) {
        if (request == null) {
            log.error("IFSC lookup validation failed: request is null");
            throw new CustomException(IfscConstants.ERR_CODE_INVALID_REQUEST, IfscConstants.MSG_INVALID_REQUEST);
        }

        if (request.getRequestInfo() == null) {
            log.error("IFSC lookup validation failed: RequestInfo is null");
            throw new CustomException(IfscConstants.ERR_CODE_INVALID_REQUEST, IfscConstants.MSG_INVALID_REQUEST);
        }

        String ifsc = request.getIfsc();
        if (StringUtils.isBlank(ifsc)) {
            log.warn("IFSC lookup validation failed: ifsc is blank");
            throw new CustomException(IfscConstants.ERR_CODE_INVALID_FORMAT, IfscConstants.MSG_BLANK_IFSC);
        }

        if (!IfscUtils.isValidIfsc(ifsc)) {
            log.warn("IFSC lookup validation failed for invalid format IFSC");
            throw new CustomException(IfscConstants.ERR_CODE_INVALID_FORMAT, IfscConstants.MSG_INVALID_FORMAT);
        }
    }
}
