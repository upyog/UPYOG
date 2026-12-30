package org.egov.vendor.repository;

import lombok.RequiredArgsConstructor;
import org.egov.vendor.repository.querybuilder.VendorMasterQueryBuilder;
import org.egov.vendor.repository.rowmapper.VendorMasterRowMapper;
import org.egov.vendor.web.models.VendorMaster;
import org.egov.vendor.web.models.VendorMasterSearchCriteria;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class VendorMasterRepository {

    private final JdbcTemplate jdbc;
    private final VendorMasterQueryBuilder queryBuilder;
    private final VendorMasterRowMapper rowMapper;

    public Optional<VendorMaster> findById(String id) {
        List<VendorMaster> rows = jdbc.query(queryBuilder.getFindByIdQuery(), rowMapper, id);
        return rows.stream().findFirst();
    }

    public List<VendorMaster> search(VendorMasterSearchCriteria criteria) {
        List<Object> params = new ArrayList<>();
        String sql = queryBuilder.getSearchQuery(criteria, params);
        return jdbc.query(sql, rowMapper, params.toArray());
    }

    public List<VendorMaster> findIdentityCandidates(VendorMaster vendor) {
        List<Object> params = new ArrayList<>();
        String sql = queryBuilder.getIdentityCandidatesQuery(vendor, params);
        return jdbc.query(sql, rowMapper, params.toArray());
    }
}
