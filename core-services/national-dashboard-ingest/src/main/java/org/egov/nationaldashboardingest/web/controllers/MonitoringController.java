package org.egov.nationaldashboardingest.web.controllers;

import org.egov.nationaldashboardingest.monitoring.MonitoringRequest;
import org.egov.nationaldashboardingest.monitoring.MonitoringResponse;
import org.egov.nationaldashboardingest.monitoring.MonitoringService;
import org.springframework.http.MediaType;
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
    public MonitoringResponse.Summary summary(@RequestBody MonitoringRequest request) {
        return monitoringService.summary(request);
    }

    @PostMapping("/calls")
    public MonitoringResponse.Calls calls(@RequestBody MonitoringRequest request) {
        return monitoringService.calls(request);
    }

    @PostMapping("/coverage")
    public MonitoringResponse.Coverage coverage(@RequestBody MonitoringRequest request) {
        return monitoringService.coverage(request);
    }

    @PostMapping("/ulbs")
    public MonitoringResponse.Ulbs ulbs(@RequestBody MonitoringRequest request) {
        return monitoringService.ulbs(request);
    }
}
