package org.egov.enums;

/**
 * Immutable creation source module for Contractor and Supplier (vendor) master records.
 *
 * <p>Stored as string values ({@link #name()}) in {@code egf_contractor.created_source} and
 * {@code egf_supplier.created_source}.</p>
 */
public enum VendorCreatedSource {

    FINANCE,
    WORKS;

    /**
     * Resolves a raw string source to a {@link VendorCreatedSource} constant (case-insensitive).
     *
     * @param source raw source string from database or request
     * @return matching {@link VendorCreatedSource}, or {@code null} if blank or unrecognized
     */
    public static VendorCreatedSource from(final String source) {
        if (source == null || source.trim().isEmpty()) {
            return null;
        }
        final String normalized = source.trim();
        for (final VendorCreatedSource s : values()) {
            if (s.name().equalsIgnoreCase(normalized)) {
                return s;
            }
        }
        return null;
    }
}
