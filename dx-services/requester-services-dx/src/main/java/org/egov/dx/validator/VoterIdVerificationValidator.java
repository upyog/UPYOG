package org.egov.dx.validator;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.util.VoterIdUtils;
import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Component;

/**
 * Dedicated validator responsible for input sanity and EPIC format validation of Voter ID requests.
 *
 * <p>Enforces the <b>Single Responsibility Principle (SRP)</b> by isolating request validation rules
 * from the service orchestration and controller layers.</p>
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@Component
@Slf4j
public class VoterIdVerificationValidator {

    /**
     * Validates incoming {@link VoterIdVerificationRequest} before dispatching to the verification service.
     *
     * @param request the Voter ID verification request payload
     * @throws CustomException if request, RequestInfo, EPIC format, or optional field bounds are invalid
     */
    public void validateVoterIdRequest(VoterIdVerificationRequest request) {
        if (request == null) {
            log.error("Voter ID verification validation failed: request is null");
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_REQUEST, VoterIdConstants.MSG_INVALID_REQUEST);
        }

        if (request.getRequestInfo() == null) {
            log.error("Voter ID verification validation failed: RequestInfo is null");
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_REQUEST, VoterIdConstants.MSG_INVALID_REQUEST);
        }

        String epicNumber = request.getEpicNumber();
        if (StringUtils.isBlank(epicNumber)) {
            log.warn("Voter ID verification validation failed: epicNumber is blank");
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_FORMAT, VoterIdConstants.MSG_BLANK_VOTER_ID);
        }

        if (!VoterIdUtils.isValidVoterId(epicNumber)) {
            log.warn("Voter ID verification validation failed for invalid format EPIC: {}",
                    VoterIdUtils.maskVoterId(epicNumber));
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_FORMAT, VoterIdConstants.MSG_INVALID_FORMAT);
        }

        if (StringUtils.isNotBlank(request.getFullName())
                && request.getFullName().trim().length() > VoterIdConstants.MAX_FULL_NAME_LENGTH) {
            log.warn("Voter ID verification validation failed: fullName exceeds {} characters",
                    VoterIdConstants.MAX_FULL_NAME_LENGTH);
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_REQUEST, VoterIdConstants.MSG_FULL_NAME_TOO_LONG);
        }

        if (StringUtils.isNotBlank(request.getState())
                && request.getState().trim().length() > VoterIdConstants.MAX_STATE_LENGTH) {
            log.warn("Voter ID verification validation failed: state exceeds {} characters",
                    VoterIdConstants.MAX_STATE_LENGTH);
            throw new CustomException(VoterIdConstants.ERR_CODE_INVALID_REQUEST, VoterIdConstants.MSG_STATE_TOO_LONG);
        }
    }
}
