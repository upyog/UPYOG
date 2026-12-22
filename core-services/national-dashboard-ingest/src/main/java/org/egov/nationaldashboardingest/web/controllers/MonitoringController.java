package org.egov.nationaldashboardingest.web.controllers;

import org.egov.nationaldashboardingest.monitoring.MonitoringDateRange;
import org.egov.nationaldashboardingest.monitoring.MonitoringService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/monitoring")
public class MonitoringController {

    private final MonitoringService monitoringService;

    public MonitoringController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(
            @RequestHeader("auth-token") String authToken,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String ulb,
            @RequestParam(required = false) String module) {
        MonitoringDateRange range =
                MonitoringDateRange.create(date, fromDate, toDate);
        return monitoringService.summary(range, state, ulb, module);
    }

    @GetMapping("/ulbs")
    public Map<String, Object> ulbs(
            @RequestHeader("auth-token") String authToken,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String state) {
        MonitoringDateRange range =
                MonitoringDateRange.create(date, fromDate, toDate);
        return monitoringService.ulbs(range, state);
    }

    @GetMapping("/coverage")
    public Map<String, Object> coverage(
            @RequestHeader("auth-token") String authToken,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String ulb,
            @RequestParam(required = false) String module) {
        MonitoringDateRange range =
                MonitoringDateRange.create(date, fromDate, toDate);
        return monitoringService.coverage(range, state, ulb, module);
    }

    @GetMapping("/calls")
    public Map<String, Object> calls(
            @RequestHeader("auth-token") String authToken,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String ulb,
            @RequestParam(required = false) String module,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        if (page < 1 || pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "page must be >= 1 and pageSize must be between 1 and 100.");
        }

        MonitoringDateRange range =
                MonitoringDateRange.create(date, fromDate, toDate);
        return monitoringService.calls(
                range, state, ulb, module, page, pageSize);
    }
}