package org.egov.vendor.web.controller;

import digit.models.coremodels.RequestInfoWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.service.v2.VendorMasterService;
import org.egov.vendor.utils.ResponseInfoFactory;
import org.egov.vendor.web.models.v2.VendorMaster;
import org.egov.vendor.web.models.v2.VendorMasterRequest;
import org.egov.vendor.web.models.v2.VendorMasterResponse;
import org.egov.vendor.web.models.v2.VendorMasterSearchCriteria;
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
@RequestMapping("/api/v2")
@RequiredArgsConstructor
public class VendorMasterV2Controller {

    private final VendorMasterService vendorMasterService;
    private final ResponseInfoFactory responseInfoFactory;

    @PostMapping("/_create")
    public ResponseEntity<VendorMasterResponse> create(@RequestBody VendorMasterRequest request) {
        if (request == null || request.getVendorMaster() == null) {
            throw new CustomException("INVALID_REQUEST", "VendorMaster details are mandatory");
        }
        VendorMaster created = vendorMasterService.create(request);
        VendorMasterResponse response = VendorMasterResponse.builder()
                .vendorMaster(List.of(created))
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/_update")
    public ResponseEntity<VendorMasterResponse> update(@RequestBody VendorMasterRequest request) {
        if (request == null || request.getVendorMaster() == null) {
            throw new CustomException("INVALID_REQUEST", "VendorMaster details are mandatory");
        }
        VendorMaster updated = vendorMasterService.update(request);
        VendorMasterResponse response = VendorMasterResponse.builder()
                .vendorMaster(List.of(updated))
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/_search")
    public ResponseEntity<VendorMasterResponse> search(
            @RequestBody RequestInfoWrapper request,
            @Valid @ModelAttribute VendorMasterSearchCriteria criteria) {
        List<VendorMaster> results = vendorMasterService.search(criteria, request.getRequestInfo());
        VendorMasterResponse response = VendorMasterResponse.builder()
                .vendorMaster(results)
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/_history")
    public Object history(
            @RequestBody RequestInfoWrapper request,
            @ModelAttribute VendorMasterSearchCriteria criteria) {
        return Map.of("history", vendorMasterService.history(criteria, request.getRequestInfo()));
    }
}
