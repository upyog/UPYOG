package org.egov.vendor.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.web.models.VendorMaster;

import java.util.Arrays;

public final class VendorMasterAccess {

    public static final String MAKER = "VENDOR_MAKER";
    public static final String APPROVER = "VENDOR_APPROVER";
    public static final String ADMIN = "VENDOR_ADMIN";
    public static final String VIEWER = "VENDOR_VIEWER";

    private VendorMasterAccess() {
    }

    public static boolean has(RequestInfo info, String... names) {
        if (info == null || info.getUserInfo() == null || info.getUserInfo().getRoles() == null) {
            return false;
        }
        User user = info.getUserInfo();
        return user.getRoles().stream().anyMatch(role -> Arrays.asList(names).contains(role.getCode())
                && (role.getTenantId() == null || role.getTenantId().equals(user.getTenantId())));
    }

    public static String require(RequestInfo info, String tenant, String... roles) {
        if (!has(info, roles) || tenant == null || !tenant.matches("[a-zA-Z0-9_-]+[.][a-zA-Z0-9_.-]+")
                || !tenant.equals(info.getUserInfo().getTenantId())
                || VendorMasterRules.blank(info.getUserInfo().getUuid())) {
            throw new CustomException("VENDOR_ACCESS_DENIED", "Vendor role and matching ULB required");
        }
        return info.getUserInfo().getUuid();
    }

    public static String mask(String value) {
        if (value == null) {
            return null;
        }
        return "****" + (value.length() > 4 ? value.substring(value.length() - 4) : "");
    }

    public static void redact(VendorMaster v) {
        v.setBank(mask(v.getBank()));
        v.setBankAccountNumber(mask(v.getBankAccountNumber()));
        v.setIfscCode(mask(v.getIfscCode()));
        v.setGstTinNo(mask(v.getGstTinNo()));
        v.setPanNo(mask(v.getPanNo()));
        if (v.getProposed() != null) {
            redact(v.getProposed());
        }
    }
}
