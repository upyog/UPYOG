package org.egov.dx.service;

import org.egov.dx.web.models.IfscLookupRequest;
import org.egov.dx.web.models.IfscLookupResponse;

/**
 * Service abstraction (DIP port) for IFSC bank and branch lookup operations.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public interface IfscLookupService {

    /**
     * Validates the IFSC code and retrieves full bank & branch details.
     *
     * @param request {@link IfscLookupRequest} containing RequestInfo and 11-character IFSC code
     * @return {@link IfscLookupResponse} with full branch details or error metadata
     */
    IfscLookupResponse lookupIfsc(IfscLookupRequest request);
}
