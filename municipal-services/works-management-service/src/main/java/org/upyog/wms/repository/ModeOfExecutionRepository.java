package org.upyog.wms.repository;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.upyog.wms.repository.querybuilder.ModeOfExecutionQueryBuilder;
import org.upyog.wms.repository.rowmapper.ModeOfExecutionRowMapper;
import org.upyog.wms.web.models.ModeOfExecution;
import org.upyog.wms.web.models.ModeOfExecutionSearchCriteria;
import org.upyog.wms.web.models.MoeDocument;
import org.upyog.wms.web.models.Seller;

/**
 * Read side of the Mode of Execution module (writes go through Kafka to egov-persister).
 * Search = one paged header query + one batched query per child table (sellers, documents).
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ModeOfExecutionRepository {

    /** Postgres allows 32767 bind parameters; stay well below it. */
    private static final int IN_CHUNK = 1000;

    private final JdbcTemplate jdbcTemplate;
    private final ModeOfExecutionQueryBuilder queryBuilder;
    private final ModeOfExecutionRowMapper rowMapper;

    public record SearchResult(List<ModeOfExecution> modeOfExecutions, long totalCount) {
    }

    private record Child<T>(String parentId, T item) {
    }

    public SearchResult search(ModeOfExecutionSearchCriteria criteria, boolean withChildren) {
        List<Object> params = new ArrayList<>();
        String sql = queryBuilder.getSearchQuery(criteria, params);
        long[] total = {0L};
        RowMapper<ModeOfExecution> header = rowMapper.header();
        List<ModeOfExecution> rows = jdbcTemplate.query(sql, (rs, i) -> {
            total[0] = rs.getLong("full_count");
            return header.mapRow(rs, i);
        }, params.toArray());

        if (rows.isEmpty() && criteria.getOffset() != null && criteria.getOffset() > 0) {
            List<Object> countParams = new ArrayList<>();
            Long count = jdbcTemplate.queryForObject(queryBuilder.getCountQuery(criteria, countParams), Long.class,
                    countParams.toArray());
            total[0] = count == null ? 0L : count;
        }
        if (withChildren && !rows.isEmpty()) {
            loadChildren(rows);
        }
        return new SearchResult(rows, total[0]);
    }

    /**
     * Case-insensitive uniqueness check for a GeM order number across all active MoE rows.
     * On _update, pass the current record's id to {@code excludeMoeId} so the row does not conflict
     * with itself.
     */
    public boolean isOrderNumberUsed(String orderNumber, String excludeMoeId) {
        if (orderNumber == null || orderNumber.isBlank()) {
            return false;
        }
        List<Object> params = new ArrayList<>();
        String sql = queryBuilder.getOrderNumberCountQuery(orderNumber, excludeMoeId, params);
        Long count = jdbcTemplate.queryForObject(sql, Long.class, params.toArray());
        return count != null && count > 0L;
    }

    private void loadChildren(List<ModeOfExecution> rows) {
        List<String> ids = rows.stream().map(ModeOfExecution::getId).toList();

        Map<String, List<Seller>> sellers = children("eg_wms_moe_seller", "moeid", ids,
                "sellerrole, createdtime, id", rowMapper.seller());
        Map<String, List<MoeDocument>> documents = children("eg_wms_moe_document", "moeid", ids,
                "documenttype, createdtime, id", rowMapper.document());

        for (ModeOfExecution moe : rows) {
            moe.setSellers(sellers.getOrDefault(moe.getId(), List.of()));
            moe.setDocuments(documents.getOrDefault(moe.getId(), List.of()));
        }
    }

    private <T> Map<String, List<T>> children(String table, String parentColumn, List<String> parentIds,
                                              String orderBy, RowMapper<T> mapper) {
        if (parentIds.isEmpty()) {
            return Map.of();
        }
        RowMapper<Child<T>> withParent = (rs, i) -> new Child<>(rs.getString(parentColumn), mapper.mapRow(rs, i));
        List<Child<T>> all = new ArrayList<>();
        for (int from = 0; from < parentIds.size(); from += IN_CHUNK) {
            List<String> chunk = parentIds.subList(from, Math.min(from + IN_CHUNK, parentIds.size()));
            List<Object> params = new ArrayList<>();
            String sql = queryBuilder.getChildQuery(table, parentColumn, chunk, orderBy, params);
            all.addAll(jdbcTemplate.query(sql, withParent, params.toArray()));
        }
        return all.stream().collect(groupingBy(Child::parentId, mapping(Child::item, toList())));
    }
}
