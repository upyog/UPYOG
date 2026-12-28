package org.egov.vendor.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import java.util.Arrays;

final class VendorAccess {
    static final String MAKER = "VENDOR_MAKER", APPROVER = "VENDOR_APPROVER",
            ADMIN = "VENDOR_ADMIN", VIEWER = "VENDOR_VIEWER";

    static boolean has(RequestInfo info, String... names) {
        if (info == null || info.getUserInfo() == null || info.getUserInfo().getRoles() == null) return false;
        var user = info.getUserInfo();
        return user.getRoles().stream().anyMatch(role -> Arrays.asList(names).contains(role.getCode())
                && (role.getTenantId() == null || role.getTenantId().equals(user.getTenantId())));
    }

    static String require(RequestInfo info, String tenant, String... roles) {
        if (!has(info, roles) || tenant == null || !tenant.matches("[a-zA-Z0-9_-]+[.][a-zA-Z0-9_.-]+")
                || !tenant.equals(info.getUserInfo().getTenantId()) || VendorRules.blank(info.getUserInfo().getUuid()))
            throw new CustomException("VENDOR_ACCESS_DENIED", "Vendor role and matching ULB required");
        return info.getUserInfo().getUuid();
    }

    static String mask(String value) {
        if (value == null) return null;
        return "****" + (value.length() > 4 ? value.substring(value.length()-4) : "");
    }

    static void redact(VendorAdditionalDetails v) {
        v.setBank(mask(v.getBank()));
        v.setBankAccountNumber(mask(v.getBankAccountNumber()));
        v.setIfscCode(mask(v.getIfscCode()));
        v.setGstTinNo(mask(v.getGstTinNo()));
        v.setPanNo(mask(v.getPanNo()));
        if (v.getProposed() != null) redact(v.getProposed());
    }
}