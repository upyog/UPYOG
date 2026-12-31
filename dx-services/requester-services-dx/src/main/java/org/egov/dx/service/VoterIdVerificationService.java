package org.egov.dx.service;

import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.dx.web.models.VoterIdVerificationResponse;

/**
 * Service abstraction (DIP port) for Voter ID (EPIC) validation and verification operations.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public interface VoterIdVerificationService {

    /**
     * Validates and verifies the given Voter ID (EPIC) number against ECI gateway or mock provider.
     *
     * @param request {@link VoterIdVerificationRequest} containing RequestInfo and EPIC number
     * @return {@link VoterIdVerificationResponse} containing validity, status, and electoral roll details
     */
    VoterIdVerificationResponse verifyVoterId(VoterIdVerificationRequest request);
}
