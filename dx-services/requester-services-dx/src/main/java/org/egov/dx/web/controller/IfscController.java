package org.egov.dx.web.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.egov.dx.service.IfscLookupService;
import org.egov.dx.util.IfscUtils;
import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.dx.web.models.IfscLookupResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller exposing IFSC bank & branch lookup endpoints for requester-services-dx.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
@RestController
@RequestMapping("/ifsc/v1")
@Slf4j
public class IfscController {

    private final IfscLookupService ifscLookupService;

    /**
     * Constructor injection satisfying Dependency Inversion Principle (DIP).
     *
     * @param ifscLookupService abstraction for IFSC lookup business operations
     */
    @Autowired
    public IfscController(IfscLookupService ifscLookupService) {
        this.ifscLookupService = ifscLookupService;
    }

    /**
     * Looks up full bank and branch details for the supplied 11-character IFSC code.
     *
     * @param request {@link IfscLookupRequest} containing RequestInfo and 11-character IFSC code
     * @return {@link ResponseEntity} wrapping {@link IfscLookupResponse} with complete bank branch details
     */
    @PostMapping("/_search")
    public ResponseEntity<IfscLookupResponse> lookupIfsc(
            @RequestBody @Valid IfscLookupRequest request) {

        String normalizedIfsc = request != null ? IfscUtils.normalizeIfsc(request.getIfsc()) : null;
        log.info("Received HTTP POST /ifsc/v1/_search for IFSC: {}", normalizedIfsc);

        IfscLookupResponse response = ifscLookupService.lookupIfsc(request);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
