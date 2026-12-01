package org.upyog.wms.repository.querybuilder;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.upyog.wms.config.WmsConfiguration;
import org.upyog.wms.web.models.ModeOfExecutionSearchCriteria;

/**
 * Builds parameterised SQL for the Mode of Execution. Every value goes through a '?' placeholder
 * (never concatenated); only whitelisted column names are placed in ORDER BY.
 */
@Component
@RequiredArgsConstructor
public class ModeOfExecutionQueryBuilder {

    private static final Pattern SAFE_IDENT = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");
    private static final Pattern SAFE_ORDER_BY = Pattern.compile(
            "^[a-zA-Z_][a-zA-Z0-9_]*(\\s+(?i:ASC|DESC))?(\\s*,\\s*[a-zA-Z_][a-zA-Z0-9_]*(\\s+(?i:ASC|DESC))?)*$");

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "createdTime", "moe.createdtime",
            "applicationNumber", "moe.applicationnumber",
            "modeOfExecution", "moe.modeofexecution");

    private static final String BASE_QUERY = """
            SELECT moe.*, COUNT(*) OVER() AS full_count
            FROM eg_wms_mode_of_execution moe
            WHERE moe.isactive = true
            """;

    private static final String COUNT_QUERY = """
            SELECT COUNT(*)
            FROM eg_wms_mode_of_execution moe
            WHERE moe.isactive = true
            """;

    private static final String ACTIVE_ORDER_NUMBER_QUERY = """
            SELECT COUNT(*)
            FROM eg_wms_mode_of_execution
            WHERE isactive = true AND UPPER(gemordernumber) = UPPER(?)
            """;

    private final WmsConfiguration config;

    /** Page of headers (with total count in every row). */
    public String getSearchQuery(ModeOfExecutionSearchCriteria criteria, List<Object> params) {
        StringBuilder sql = new StringBuilder(BASE_QUERY);
        addFilters(criteria, sql, params);

        String column = criteria.getSortBy() == null ? "moe.createdtime"
                : SORT_COLUMNS.getOrDefault(criteria.getSortBy(), "moe.createdtime");
        String order = "ASC".equalsIgnoreCase(criteria.getSortOrder()) ? "ASC" : "DESC";
        sql.append(" ORDER BY ").append(column).append(' ').append(order).append(" NULLS LAST, moe.id");

        sql.append(" LIMIT ? OFFSET ?");
        params.add(limit(criteria));
        params.add(criteria.getOffset() == null ? 0 : criteria.getOffset());
        return sql.toString();
    }

    public String getCountQuery(ModeOfExecutionSearchCriteria criteria, List<Object> params) {
        StringBuilder sql = new StringBuilder(COUNT_QUERY);
        addFilters(criteria, sql, params);
        return sql.toString();
    }

    /** Count of active rows that hold the given GeM Order Number (used for uniqueness check). */
    public String getOrderNumberCountQuery(String orderNumber, String excludeMoeId, List<Object> params) {
        StringBuilder sql = new StringBuilder(ACTIVE_ORDER_NUMBER_QUERY);
        params.add(orderNumber);
        if (excludeMoeId != null && !excludeMoeId.isBlank()) {
            sql.append(" AND id <> ?");
            params.add(excludeMoeId);
        }
        return sql.toString();
    }

    public int limit(ModeOfExecutionSearchCriteria criteria) {
        int limit = criteria.getLimit() == null ? config.getDefaultLimit() : criteria.getLimit();
        return Math.min(limit, config.getMaxLimit());
    }

    /**
     * Child rows of the given MoEs. Identifiers are validated against a strict allowlist regex
     * so they can never carry injected SQL even if a future caller passes unchecked input.
     */
    public String getChildQuery(String table, String parentColumn, Collection<String> parentIds,
                                String orderBy, List<Object> params) {
        requireIdent(table, "table");
        requireIdent(parentColumn, "parentColumn");
        requireOrderBy(orderBy);
        params.addAll(parentIds);
        return "SELECT * FROM " + table + " WHERE " + parentColumn + " IN (" + placeholders(parentIds.size())
                + ") AND isactive = true ORDER BY " + orderBy;
    }

    private static void requireIdent(String value, String field) {
        if (value == null || !SAFE_IDENT.matcher(value).matches()) {
            throw new IllegalArgumentException("Unsafe SQL identifier for " + field + ": " + value);
        }
    }

    private static void requireOrderBy(String value) {
        if (value == null || !SAFE_ORDER_BY.matcher(value).matches()) {
            throw new IllegalArgumentException("Unsafe ORDER BY clause: " + value);
        }
    }

    private void addFilters(ModeOfExecutionSearchCriteria c, StringBuilder sql, List<Object> params) {
        if (c.getTenantId().contains(".")) {
            sql.append(" AND moe.tenantid = ?");
            params.add(c.getTenantId());
        } else {
            sql.append(" AND (moe.tenantid = ? OR moe.tenantid LIKE ?)");
            params.add(c.getTenantId());
            params.add(c.getTenantId() + ".%");
        }
        in(sql, params, "moe.id", c.getIds());
        in(sql, params, "moe.applicationnumber", c.getApplicationNumbers());
        in(sql, params, "moe.actionplanid", c.getActionPlanIds());
        in(sql, params, "moe.actionplannumber", c.getActionPlanNumbers());
        in(sql, params, "moe.projectid", c.getProjectIds());
        in(sql, params, "moe.componentid", c.getComponentIds());
        in(sql, params, "moe.componentnumber", c.getComponentNumbers());
        in(sql, params, "moe.modeofexecution", c.getModesOfExecution());
        eq(sql, params, "moe.procurementtype", c.getProcurementType());
        eq(sql, params, "moe.financialyear", c.getFinancialYear());
        eq(sql, params, "moe.scheme", c.getSchemeCode());
        eq(sql, params, "moe.createdby", c.getCreatedBy());
        if (c.getFromDate() != null) {
            sql.append(" AND moe.createdtime >= ?");
            params.add(c.getFromDate());
        }
        if (c.getToDate() != null) {
            sql.append(" AND moe.createdtime <= ?");
            params.add(c.getToDate());
        }
    }

    private static void eq(StringBuilder sql, List<Object> params, String column, Object value) {
        if (value != null) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(value);
        }
    }

    private static void in(StringBuilder sql, List<Object> params, String column, List<String> values) {
        if (values != null && !values.isEmpty()) {
            sql.append(" AND ").append(column).append(" IN (").append(placeholders(values.size())).append(')');
            params.addAll(values);
        }
    }

    private static String placeholders(int count) {
        return java.util.stream.Stream.generate(() -> "?").limit(count).collect(Collectors.joining(", "));
    }
}
