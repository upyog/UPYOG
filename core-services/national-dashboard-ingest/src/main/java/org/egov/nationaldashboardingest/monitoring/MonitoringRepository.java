package org.egov.nationaldashboardingest.monitoring;

import org.egov.nationaldashboardingest.utils.ExternalApiAuditConstants;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Read-only queries for the dashboard monitoring APIs. */
@Repository
public class MonitoringRepository {

    private static final ZoneId DASHBOARD_ZONE = ZoneId.of("Asia/Kolkata");
    private final JdbcTemplate jdbcTemplate;

    public MonitoringRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record Counts(long totalCalls, long successCalls, long failedCalls,
                         long initiatedCalls, long avgDurationMs) {}

    public Counts summary(MonitoringDateRange range, String state, String ulb, String module) {
        SqlFilter filter = auditFilter(range, state, ulb, module);
        String sql = "SELECT COUNT(*) AS total_calls, "
                + "COUNT(*) FILTER (WHERE m.status = 'SUCCESS') AS success_calls, "
                + "COUNT(*) FILTER (WHERE m.status IN ('FAILED', 'TIMED_OUT')) AS failed_calls, "
                + "COUNT(*) FILTER (WHERE m.status = 'INITIATED') AS initiated_calls, "
                + "COALESCE(ROUND(AVG(m.duration_ms) FILTER (WHERE m.duration_ms IS NOT NULL)), 0) AS avg_duration_ms "
                + "FROM ug_external_api_message_detail m WHERE " + filter.where();
        return jdbcTemplate.queryForObject(sql, (rs, row) -> new Counts(
                rs.getLong("total_calls"), rs.getLong("success_calls"), rs.getLong("failed_calls"),
                rs.getLong("initiated_calls"), rs.getLong("avg_duration_ms")), filter.args().toArray());
    }

    public List<MonitoringResponse.Ulb> ulbs(MonitoringDateRange range, String state) {
        StringBuilder sql = new StringBuilder("SELECT DISTINCT split_part(n.datakey, ':', 4) AS ulb, "
                + "split_part(n.datakey, ':', 6) AS state "
                + "FROM nss_ingest_data n WHERE " + nssDateCondition("n.datakey")
                + " AND split_part(n.datakey, ':', 4) <> ''");
        List<Object> args = dateArgs(range);
        if (notBlank(state)) {
            sql.append(" AND split_part(n.datakey, ':', 6) = ?");
            args.add(state.trim());
        }
        sql.append(" ORDER BY state, ulb");
        return jdbcTemplate.query(sql.toString(), (rs, row) -> new MonitoringResponse.Ulb(
                rs.getString("ulb"), rs.getString("state")), args.toArray());
    }

    public List<MonitoringResponse.Day> coverage(MonitoringDateRange range, String state, String ulb, String module) {
        StringBuilder sql = new StringBuilder("SELECT to_char(to_date(split_part(n.datakey, ':', 1), 'DD-MM-YYYY'), 'YYYY-MM-DD') AS date, "
                + "COUNT(*) AS record_count, "
                + "COUNT(DISTINCT split_part(n.datakey, ':', 4)) AS ulb_count, "
                + "COUNT(DISTINCT split_part(n.datakey, ':', 2)) AS module_count "
                + "FROM nss_ingest_data n WHERE " + nssDateCondition("n.datakey"));
        List<Object> args = dateArgs(range);
        appendNssFilters(sql, args, state, ulb, module, "n.datakey");
        sql.append(" GROUP BY to_date(split_part(n.datakey, ':', 1), 'DD-MM-YYYY') ORDER BY date");
        return jdbcTemplate.query(sql.toString(), (rs, row) -> new MonitoringResponse.Day(
                rs.getString("date"), rs.getLong("record_count"),
                rs.getLong("ulb_count"), rs.getLong("module_count")), args.toArray());
    }

    public List<MonitoringResponse.Call> calls(MonitoringDateRange range, String state, String ulb,
                                           String module, int limit, long offset) {
        SqlFilter filter = auditFilter(range, state, ulb, module);
        String sql = "SELECT m.correlation_id, m.tenant_id, m.external_api_name, m.direction, "
                + "m.request_time, m.response_time, m.duration_ms, m.status, m.http_status_code, m.retry_count, "
                + "r.id AS raw_detail_id, r.payload_size_bytes, "
                + "e.error_code, e.error_type, LEFT(e.error_message, 500) AS error_message "
                + "FROM ug_external_api_message_detail m "
                + "LEFT JOIN LATERAL (SELECT id, payload_size_bytes "
                + "FROM ug_external_api_message_raw_detail WHERE correlation_id = m.correlation_id "
                + "ORDER BY created_time LIMIT 1) r ON TRUE "
                + "LEFT JOIN LATERAL (SELECT error_code, error_type, error_message "
                + "FROM ug_external_api_error_detail WHERE correlation_id = m.correlation_id "
                + "ORDER BY created_time LIMIT 1) e ON TRUE WHERE " + filter.where()
                + " ORDER BY m.request_time DESC, m.correlation_id LIMIT ? OFFSET ?";
        List<Object> args = new ArrayList<>(filter.args());
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(sql, (rs, row) -> new MonitoringResponse.Call(
                rs.getString("correlation_id"), rs.getString("tenant_id"),
                rs.getString("external_api_name"), rs.getString("direction"),
                rs.getLong("request_time"), rs.getObject("response_time", Long.class),
                rs.getObject("duration_ms", Long.class), rs.getString("status"),
                rs.getObject("http_status_code", Integer.class), rs.getInt("retry_count"),
                rs.getString("raw_detail_id"), rs.getObject("payload_size_bytes", Long.class),
                rs.getString("error_code"), rs.getString("error_type"), rs.getString("error_message")), args.toArray());
    }

    public long countCalls(MonitoringDateRange range, String state, String ulb, String module) {
        SqlFilter filter = auditFilter(range, state, ulb, module);
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ug_external_api_message_detail m WHERE "
                + filter.where(), Long.class, filter.args().toArray());
        return count == null ? 0 : count;
    }

    private SqlFilter auditFilter(MonitoringDateRange range, String state, String ulb, String module) {
        StringBuilder where = new StringBuilder("m.request_time >= ? AND m.request_time < ? "
                + "AND m.external_api_name = ? AND m.direction = ?");
        List<Object> args = new ArrayList<>();
        args.add(range.fromDate().atStartOfDay(DASHBOARD_ZONE).toInstant().toEpochMilli());
        args.add(range.toDate().plusDays(1).atStartOfDay(DASHBOARD_ZONE).toInstant().toEpochMilli());
        args.add(ExternalApiAuditConstants.API_NATIONAL_DASHBOARD_METRIC_INGEST);
        args.add(ExternalApiAuditConstants.DIRECTION_INBOUND);
        if (notBlank(ulb)) {
            where.append(" AND m.tenant_id = ?");
            args.add(ulb.trim());
        }
        if (notBlank(state) || notBlank(module)) {
            where.append(" AND EXISTS (SELECT 1 FROM nss_ingest_data n WHERE split_part(n.datakey, ':', 4) = m.tenant_id AND ")
                    .append(nssDateCondition("n.datakey"));
            args.addAll(dateArgs(range));
            if (notBlank(state)) {
                where.append(" AND split_part(n.datakey, ':', 6) = ?");
                args.add(state.trim());
            }
            if (notBlank(module)) {
                where.append(" AND split_part(n.datakey, ':', 2) = ?");
                args.add(module.trim());
            }
            where.append(')');
        }
        return new SqlFilter(where.toString(), args);
    }

    private static void appendNssFilters(StringBuilder sql, List<Object> args,
                                         String state, String ulb, String module, String column) {
        if (notBlank(state)) {
            sql.append(" AND split_part(").append(column).append(", ':', 6) = ?");
            args.add(state.trim());
        }
        if (notBlank(ulb)) {
            sql.append(" AND split_part(").append(column).append(", ':', 4) = ?");
            args.add(ulb.trim());
        }
        if (notBlank(module)) {
            sql.append(" AND split_part(").append(column).append(", ':', 2) = ?");
            args.add(module.trim());
        }
    }

    private static String nssDateCondition(String column) {
        return "to_date(split_part(" + column + ", ':', 1), 'DD-MM-YYYY') BETWEEN ? AND ?";
    }

    private static List<Object> dateArgs(MonitoringDateRange range) {
        return new ArrayList<>(List.of(range.fromDate(), range.toDate()));
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private record SqlFilter(String where, List<Object> args) { }
}
