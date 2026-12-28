package org.egov.vendor.specifications;

import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.data.jpa.domain.Specification;

public class VendorSpecifications {

    public static Specification<VendorAdditionalDetails> hasVendorAdditionalDetailsId(String vendorAdditionalDetailsId) {
        return (root, query, criteriaBuilder) ->
                vendorAdditionalDetailsId != null ? criteriaBuilder.equal(root.get("vendorAdditionalDetailsId"), vendorAdditionalDetailsId) : null;
    }

    public static Specification<VendorAdditionalDetails> hasTenantId(String tenantId) {
        return (root, query, criteriaBuilder) ->
                tenantId != null ? criteriaBuilder.equal(root.get("tenantId"), tenantId) : null;
    }

    public static Specification<VendorAdditionalDetails> hasVendorId(String vendorId) {
        return (root, query, criteriaBuilder) ->
                vendorId != null ? criteriaBuilder.equal(root.get("vendorId"), vendorId) : null;
    }

    public static Specification<VendorAdditionalDetails> hasStatus(String status) {
        return (root, query, criteriaBuilder) ->
                status != null ? criteriaBuilder.equal(root.get("status"), status) : null;
    }

    public static Specification<VendorAdditionalDetails> hasVendorType(String vendorType) {
        return (root, query, criteriaBuilder) ->
                vendorType != null ? criteriaBuilder.equal(root.get("vendorType"), vendorType) : null;
    }

    public static Specification<VendorAdditionalDetails> hasRegistrationNo(String registrationNo) {
        return (root, query, criteriaBuilder) ->
                registrationNo != null ? criteriaBuilder.equal(root.get("registrationNo"), registrationNo) : null;
    }

    public static Specification<VendorAdditionalDetails> hasCode(String code) {
        return (root, query, criteriaBuilder) ->
                code != null ? criteriaBuilder.equal(criteriaBuilder.lower(root.get("code")), code.toLowerCase()) : null;
    }

    public static Specification<VendorAdditionalDetails> hasName(String name) {
        return (root, query, criteriaBuilder) ->
                name != null ? criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), "%" + name.toLowerCase() + "%") : null;
    }

    public static Specification<VendorAdditionalDetails> hasApprovalStatus(String status) {
        return (root, query, criteriaBuilder) ->
                status != null ? criteriaBuilder.equal(root.get("approvalStatus"), status) : null;
    }
}
