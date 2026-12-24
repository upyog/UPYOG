package org.egov.vendor.repository;

import lombok.RequiredArgsConstructor;
import org.egov.vendor.repository.querybuilder.VendorQueryBuilder;
import org.egov.vendor.repository.rowmapper.VendorRowMapper;
import org.egov.vendor.web.models.AuditDetails;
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

    public VendorAdditionalDetails save(VendorAdditionalDetails v) {
        AuditDetails audit = v.getAuditDetails();
        jdbc.update(
                queryBuilder.getUpsertQuery(),
                v.getVendorAdditionalDetailsId(),
                v.getVendorId(),
                v.getTenantId(),
                v.getCode(),
                v.getName(),
                v.getVendorEmail(),
                v.getContactPerson(),
                v.getVendorMobileNumber(),
                v.getIfscCode(),
                v.getBank(),
                v.getBankAccountNumber(),
                v.getNarration(),
                v.getPanNo(),
                v.getGstTinNo(),
                v.getGstRegisteredState(),
                v.getVendorType(),
                v.getRegistrationNo(),
                v.getEntityType(),
                v.getCorrespondenceAddressLine1(),
                v.getCorrespondenceAddressLine2(),
                v.getCorrespondenceCity(),
                v.getCorrespondenceState(),
                v.getCorrespondencePin(),
                v.getPermanentAddressLine1(),
                v.getPermanentAddressLine2(),
                v.getPermanentCity(),
                v.getPermanentState(),
                v.getPermanentPin(),
                v.getFaxNumber(),
                v.getCompanyWebsiteUrl(),
                v.getPreviousName(),
                v.getBlacklistReason(),
                v.getBlacklistOrderReference(),
                v.getApplicationNumber(),
                v.getIntegrationMode(),
                v.getApprovalStatus(),
                v.getStatus(),
                v.isActive(),
                v.getEpfNo(),
                v.getEsiNo(),
                v.getRevision() == null ? 0L : v.getRevision(),
                v.getConfigurationVersion(),
                v.getReviewId(),
                v.getSubmittedBy(),
                v.getPendingSnapshot(),
                v.isPublished(),
                audit == null ? null : audit.getCreatedBy(),
                audit == null ? null : audit.getLastModifiedBy(),
                audit == null ? null : audit.getCreatedTime(),
                audit == null ? null : audit.getLastModifiedTime()
        );
        return v;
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
