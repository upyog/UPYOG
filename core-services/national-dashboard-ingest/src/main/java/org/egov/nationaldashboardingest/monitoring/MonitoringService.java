package org.egov.nationaldashboardingest.monitoring;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.nationaldashboardingest.utils.ResponseInfoFactory;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Service;

@Service
public class MonitoringService {

    private final MonitoringRepository repository;

    public MonitoringService(MonitoringRepository repository) {
        this.repository = repository;
    }

    public MonitoringResponse.Summary summary(MonitoringRequest request) {
        MonitoringDateRange range = validate(request);
        var counts = repository.summary(range, request.getState(), request.getUlb(), request.getModule());
        return new MonitoringResponse.Summary(info(request), range.fromDate().toString(), range.toDate().toString(),
                counts.totalCalls(), counts.successCalls(), counts.failedCalls(),
                counts.initiatedCalls(), counts.avgDurationMs());
    }

    public MonitoringResponse.Calls calls(MonitoringRequest request) {
        MonitoringDateRange range = validate(request);
        int page = request.getPage() == null ? 1 : request.getPage();
        int pageSize = request.getPageSize() == null ? 50 : request.getPageSize();
        if (page < 1 || pageSize < 1 || pageSize > 100) {
            throw new CustomException("INVALID_PAGINATION", "page must be positive and pageSize must be 1 to 100.");
        }
        long offset = (long) (page - 1) * pageSize;
        long total = repository.countCalls(range, request.getState(), request.getUlb(), request.getModule());
        var calls = repository.calls(range, request.getState(), request.getUlb(), request.getModule(), pageSize, offset);
        return new MonitoringResponse.Calls(info(request), range.fromDate().toString(), range.toDate().toString(),
                calls, page, pageSize, total);
    }

    public MonitoringResponse.Coverage coverage(MonitoringRequest request) {
        MonitoringDateRange range = validate(request);
        var days = repository.coverage(range, request.getState(), request.getUlb(), request.getModule());
        return new MonitoringResponse.Coverage(info(request), range.fromDate().toString(), range.toDate().toString(), days);
    }

    public MonitoringResponse.Ulbs ulbs(MonitoringRequest request) {
        MonitoringDateRange range = validate(request);
        var ulbs = repository.ulbs(range, request.getState());
        return new MonitoringResponse.Ulbs(info(request), range.fromDate().toString(), range.toDate().toString(), ulbs);
    }

    private static MonitoringDateRange validate(MonitoringRequest request) {
        // The gateway must verify the token and authorize access to the monitoring routes.
        RequestInfo info = request.getRequestInfo();
        if (info == null || info.getAuthToken() == null || info.getAuthToken().isBlank()) {
            throw new CustomException("MISSING_AUTH_TOKEN", "RequestInfo.authToken is required.");
        }
        return MonitoringDateRange.create(request.getDate(), request.getFromDate(), request.getToDate());
    }

    private static ResponseInfo info(MonitoringRequest request) {
        return ResponseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true);
    }
}
