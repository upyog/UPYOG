package org.egov.nationaldashboardingest.web.controllers;

import jakarta.validation.Valid;
import org.egov.nationaldashboardingest.monitoring.MonitoringRequest;
import org.egov.nationaldashboardingest.monitoring.MonitoringResponse;
import org.egov.nationaldashboardingest.monitoring.MonitoringService;
import org.egov.nationaldashboardingest.utils.ResponseInfoFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/monitoring", consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)
public class MonitoringController {

    private final MonitoringService monitoringService;

    public MonitoringController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @PostMapping("/summary")
    public ResponseEntity<MonitoringResponse.Summary> summary(@Valid @RequestBody MonitoringRequest request) {
        var result = monitoringService.summary(request);
        MonitoringResponse.Summary response = MonitoringResponse.Summary.builder()
                .responseInfo(ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .fromDate(result.range().fromDate().toString())
                .toDate(result.range().toDate().toString())
                .totalCalls(result.data().totalCalls())
                .successCalls(result.data().successCalls())
                .failedCalls(result.data().failedCalls())
                .initiatedCalls(result.data().initiatedCalls())
                .avgDurationMs(result.data().avgDurationMs())
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/calls")
    public ResponseEntity<MonitoringResponse.Calls> calls(@Valid @RequestBody MonitoringRequest request) {
        var result = monitoringService.calls(request);
        MonitoringResponse.Calls response = MonitoringResponse.Calls.builder()
                .responseInfo(ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .fromDate(result.range().fromDate().toString())
                .toDate(result.range().toDate().toString())
                .calls(result.data().calls())
                .page(result.data().page())
                .pageSize(result.data().pageSize())
                .total(result.data().total())
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/coverage")
    public ResponseEntity<MonitoringResponse.Coverage> coverage(@Valid @RequestBody MonitoringRequest request) {
        var result = monitoringService.coverage(request);
        MonitoringResponse.Coverage response = MonitoringResponse.Coverage.builder()
                .responseInfo(ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .fromDate(result.range().fromDate().toString())
                .toDate(result.range().toDate().toString())
                .coverage(result.data())
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/ulbs")
    public ResponseEntity<MonitoringResponse.Ulbs> ulbs(@Valid @RequestBody MonitoringRequest request) {
        var result = monitoringService.ulbs(request);
        MonitoringResponse.Ulbs response = MonitoringResponse.Ulbs.builder()
                .responseInfo(ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .fromDate(result.range().fromDate().toString())
                .toDate(result.range().toDate().toString())
                .ulbs(result.data())
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
