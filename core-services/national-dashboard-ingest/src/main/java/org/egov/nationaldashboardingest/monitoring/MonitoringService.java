package org.egov.nationaldashboardingest.monitoring;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class MonitoringService {

    private final MonitoringRepository repository;

    public MonitoringService(MonitoringRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> summary(MonitoringDateRange range, String state, String ulb, String module) {
        return response(range, repository.summary(range, state, ulb, module));
    }

    public Map<String, Object> ulbs(MonitoringDateRange range, String state) {
        Map<String, Object> response = response(range, Map.of());
        response.put("ulbs", repository.ulbs(range, state));
        return response;
    }

    public Map<String, Object> coverage(MonitoringDateRange range, String state, String ulb, String module) {
        Map<String, Object> response = response(range, Map.of());
        response.put("coverage", repository.coverage(range, state, ulb, module));
        return response;
    }

    public Map<String, Object> calls(MonitoringDateRange range, String state, String ulb, String module,
                                    int page, int pageSize) {
        long total = repository.countCalls(range, state, ulb, module);
        Map<String, Object> response = response(range, Map.of());
        response.put("calls", repository.calls(range, state, ulb, module, pageSize, (page - 1) * pageSize));
        response.put("page", page);
        response.put("pageSize", pageSize);
        response.put("total", total);
        return response;
    }

    private static Map<String, Object> response(MonitoringDateRange range, Map<String, Object> data) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("fromDate", range.fromDate().toString());
        response.put("toDate", range.toDate().toString());
        response.putAll(data);
        return response;
    }
}
