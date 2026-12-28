package org.egov.vendor.repository;

import lombok.RequiredArgsConstructor;
import org.egov.vendor.repository.querybuilder.VendorQueryBuilder;
import org.egov.vendor.repository.rowmapper.VendorRowMapper;
import org.egov.vendor.web.models.SearchCriteria;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class VendorJdbcRepository {

    private final JdbcTemplate jdbc;
    private final VendorQueryBuilder queryBuilder;
    private final VendorRowMapper rowMapper;

    public Optional<VendorAdditionalDetails> findById(String id) {
        List<VendorAdditionalDetails> rows = jdbc.query(queryBuilder.getFindByIdQuery(), rowMapper, id);
        return rows.stream().findFirst();
    }

    public List<VendorAdditionalDetails> search(SearchCriteria criteria) {
        List<Object> params = new ArrayList<>();
        String sql = queryBuilder.getSearchQuery(criteria, params);
        return jdbc.query(sql, rowMapper, params.toArray());
    }

    public List<VendorAdditionalDetails> findIdentityCandidates(VendorAdditionalDetails vendor) {
        List<Object> params = new ArrayList<>();
        String sql = queryBuilder.getIdentityCandidatesQuery(vendor, params);
        return jdbc.query(sql, rowMapper, params.toArray());
    }
}
