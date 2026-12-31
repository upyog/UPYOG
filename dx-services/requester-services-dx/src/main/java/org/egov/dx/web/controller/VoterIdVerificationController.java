package org.egov.dx.web.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.egov.dx.service.VoterIdVerificationService;
import org.egov.dx.util.VoterIdConstants;
import org.egov.dx.util.VoterIdUtils;
import org.egov.dx.web.models.VoterIdVerificationRequest;
import org.egov.dx.web.models.VoterIdVerificationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller exposing Voter ID (EPIC) validation and verification endpoints for requester-services-dx.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@RestController
@RequestMapping("/voterid/v1")
@Slf4j
public class VoterIdVerificationController {

    private final VoterIdVerificationService voterIdVerificationService;

    /**
     * Constructor injection satisfying Dependency Inversion Principle (DIP).
     *
     * @param voterIdVerificationService abstraction for Voter ID verification business operations
     */
    @Autowired
    public VoterIdVerificationController(VoterIdVerificationService voterIdVerificationService) {
        this.voterIdVerificationService = voterIdVerificationService;
    }

    /**
     * Validates and verifies the supplied Voter ID (EPIC) number against the ECI gateway or mock provider.
     *
     * @param request {@link VoterIdVerificationRequest} containing RequestInfo and 10-character EPIC number
     * @return {@link ResponseEntity} wrapping {@link VoterIdVerificationResponse}
     */
    @PostMapping("/_verify")
    public ResponseEntity<VoterIdVerificationResponse> verifyVoterId(
            @RequestBody @Valid VoterIdVerificationRequest request) {

        String maskedEpic = request != null
                ? VoterIdUtils.maskVoterId(request.getEpicNumber())
                : VoterIdConstants.DEFAULT_MASKED_VOTER_ID;
        log.info("Received HTTP POST /voterid/v1/_verify for masked EPIC: {}", maskedEpic);

        VoterIdVerificationResponse response = voterIdVerificationService.verifyVoterId(request);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
