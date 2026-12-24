package org.egov.vendor.web.controller;

import digit.models.coremodels.RequestInfoWrapper;
import jakarta.validation.Valid;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.repository.dto.VendorDetailsDTO;
import org.egov.vendor.service.VendorService;
import org.egov.vendor.utils.ResponseInfoFactory;
import org.egov.vendor.web.models.SearchCriteria;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.egov.vendor.web.models.VendorAdditionalDetailsRequest;
import org.egov.vendor.web.models.VendorAdditionalDetailsResponse;
import org.egov.vendor.web.models.VendorPlusAdditionalDetailsResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class VendorController {

    private final VendorService vendorService;
    private final ResponseInfoFactory responseInfoFactory;

    public VendorController(VendorService vendorService, ResponseInfoFactory responseInfoFactory) {
        this.vendorService = vendorService;
        this.responseInfoFactory = responseInfoFactory;
    }

    @PostMapping("_create")
    public ResponseEntity<VendorAdditionalDetailsResponse> createContractor(
            @RequestBody VendorAdditionalDetailsRequest request) {
        if (request == null || request.getVendorAdditionalDetails() == null) {
            throw new CustomException("INVALID_REQUEST", "Vendor details are mandatory");
        }

        VendorAdditionalDetails vendorAdditionalDetail = vendorService.saveVendor(request);
        VendorAdditionalDetailsResponse response = VendorAdditionalDetailsResponse.builder()
                .vendorAdditionalDetails(List.of(vendorAdditionalDetail))
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("_update")
    public ResponseEntity<VendorAdditionalDetailsResponse> updateContractor(
            @RequestBody VendorAdditionalDetailsRequest request) {
        if (request == null || request.getVendorAdditionalDetails() == null) {
            throw new CustomException("INVALID_REQUEST", "Vendor details are mandatory");
        }

        VendorAdditionalDetails vendorAdditionalDetail = vendorService.updateVendor(request);
        VendorAdditionalDetailsResponse response = VendorAdditionalDetailsResponse.builder()
                .vendorAdditionalDetails(List.of(vendorAdditionalDetail))
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/_search")
    public ResponseEntity<VendorAdditionalDetailsResponse> searchVendors(
            @RequestBody RequestInfoWrapper request,
            @Valid @ModelAttribute SearchCriteria searchCriteria) {

        List<VendorAdditionalDetails> vendorAdditionalDetails =
                vendorService.searchVendors(searchCriteria, request.getRequestInfo());
        VendorAdditionalDetailsResponse response = VendorAdditionalDetailsResponse.builder()
                .vendorAdditionalDetails(vendorAdditionalDetails)
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/vendorPlusAdditional/_search")
    public ResponseEntity<VendorPlusAdditionalDetailsResponse> searchVendorsAndDetails(
            @RequestBody RequestInfoWrapper request,
            @Valid @ModelAttribute SearchCriteria searchCriteria) {

        List<VendorDetailsDTO> vendorDetails =
                vendorService.searchVendorsAndDetails(searchCriteria, request.getRequestInfo());
        VendorPlusAdditionalDetailsResponse response = VendorPlusAdditionalDetailsResponse.builder()
                .vendorDetailsDTO(vendorDetails)
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/_history")
    public Object history(@RequestBody RequestInfoWrapper request, @ModelAttribute SearchCriteria criteria) {
        return Map.of("history", vendorService.history(criteria, request.getRequestInfo()));
    }
}
