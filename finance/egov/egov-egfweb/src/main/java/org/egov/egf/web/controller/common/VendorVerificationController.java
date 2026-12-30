/*
 *    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
 *    accountability and the service delivery of the government  organizations.
 *
 *     Copyright (C) 2026  eGovernments Foundation
 *
 *     The updated version of eGov suite of products as by eGovernments Foundation
 *     is available at http://www.egovernments.org
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program. If not, see http://www.gnu.org/licenses/ or
 *     http://www.gnu.org/licenses/gpl.html .
 */
package org.egov.egf.web.controller.common;

import org.egov.egf.masters.services.RequesterServicedxVerification;
import org.egov.egf.masters.services.RequesterServicedxVerification.GstVerificationResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.IfscLookupResult;
import org.egov.egf.masters.services.RequesterServicedxVerification.PanVerificationResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Same-origin AJAX proxy controller allowing Contractor and Supplier UI forms to validate
 * GSTIN, PAN, and IFSC values via {@code requester-services-dx} without cross-origin issues.
 */
@RestController
@RequestMapping(value = "/vendor/verify", produces = MediaType.APPLICATION_JSON_VALUE)
public class VendorVerificationController {

    @Autowired
    private RequesterServicedxVerification requesterServicedxVerification;

    /**
     * Validates a GSTIN and returns taxpayer details including registered state.
     *
     * @param gstin 15-character GSTIN
     * @return {@link GstVerificationResult}
     */
    @RequestMapping(value = "/gstin", method = { RequestMethod.GET, RequestMethod.POST })
    public GstVerificationResult verifyGstin(@RequestParam("gstin") final String gstin) {
        return requesterServicedxVerification.verifyGstin(gstin, null);
    }

    /**
     * Validates a PAN number and optionally matches holder name.
     *
     * @param pan  10-character PAN
     * @param name optional legal/holder name
     * @return {@link PanVerificationResult}
     */
    @RequestMapping(value = "/pan", method = { RequestMethod.GET, RequestMethod.POST })
    public PanVerificationResult verifyPan(@RequestParam("pan") final String pan,
            @RequestParam(value = "name", required = false) final String name) {
        return requesterServicedxVerification.verifyPan(pan, name, null);
    }

    /**
     * Looks up bank and branch details for an 11-character IFSC code.
     *
     * @param ifsc 11-character IFSC code
     * @return {@link IfscLookupResult}
     */
    @RequestMapping(value = "/ifsc", method = { RequestMethod.GET, RequestMethod.POST })
    public IfscLookupResult lookupIfsc(@RequestParam("ifsc") final String ifsc) {
        return requesterServicedxVerification.lookupIfsc(ifsc, null);
    }
}
