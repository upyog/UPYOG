package org.egov.enums;

/**
 * Approval workflow statuses for Contractor and Supplier (vendor) master records.
 *
 * <p>Stored as string values ({@link #name()}) in {@code egf_contractor.approvalstatus} and
 * {@code egf_supplier.approvalstatus}.</p>
 */
public enum VendorApprovalStatus {

    PENDING_CREATE,
    PENDING_UPDATE,
    APPROVED,
    REJECTED;

    /**
     * Resolves a raw string status to a {@link VendorApprovalStatus} constant (case-insensitive).
     *
     * @param status raw status string from database or request
     * @return matching {@link VendorApprovalStatus}, or {@code null} if blank or unrecognized
     */
    public static VendorApprovalStatus from(final String status) {
        if (status == null || status.trim().isEmpty()) {
            return null;
        }
        final String normalized = status.trim();
        for (final VendorApprovalStatus s : values()) {
            if (s.name().equalsIgnoreCase(normalized)) {
                return s;
            }
        }
        return null;
    }

    /**
     * Returns {@code true} when the given status represents a pending approval request
     * ({@link #PENDING_CREATE} or {@link #PENDING_UPDATE}).
     *
     * @param status raw approval status string
     * @return {@code true} if pending create or update approval, {@code false} otherwise
     */
    public static boolean isPending(final String status) {
        final VendorApprovalStatus parsed = from(status);
        return parsed == PENDING_CREATE || parsed == PENDING_UPDATE;
    }
}
