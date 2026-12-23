package org.egov.nationaldashboardingest.monitoring;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Builder;
import org.egov.common.contract.response.ResponseInfo;

import java.util.List;

/** Response contracts for the four ingestion monitoring endpoints. */
public final class MonitoringResponse {
    private MonitoringResponse() {}

    @Builder
    public record Summary(
            @JsonProperty("ResponseInfo") ResponseInfo responseInfo,
            String fromDate, String toDate,
            @JsonProperty("total_calls") long totalCalls,
            @JsonProperty("success_calls") long successCalls,
            @JsonProperty("failed_calls") long failedCalls,
            @JsonProperty("initiated_calls") long initiatedCalls,
            @JsonProperty("avg_duration_ms") long avgDurationMs) {}

    @Builder
    public record Calls(
            @JsonProperty("ResponseInfo") ResponseInfo responseInfo,
            String fromDate, String toDate, List<Call> calls,
            int page, int pageSize, long total) {}

    @Builder
    public record Coverage(
            @JsonProperty("ResponseInfo") ResponseInfo responseInfo,
            String fromDate, String toDate, List<Day> coverage) {}

    @Builder
    public record Ulbs(
            @JsonProperty("ResponseInfo") ResponseInfo responseInfo,
            String fromDate, String toDate, List<Ulb> ulbs) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Call(
            String correlationId, String tenantId, String externalApiName, String direction,
            long requestTime, Long responseTime, Long durationMs, String status,
            Integer httpStatusCode, int retryCount, String rawDetailId, Long payloadSizeBytes,
            String errorCode, String errorType, String errorMessage) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Day(String date, long recordCount, long ulbCount, long moduleCount) {}

    public record Ulb(String ulb, String state) {}
}
