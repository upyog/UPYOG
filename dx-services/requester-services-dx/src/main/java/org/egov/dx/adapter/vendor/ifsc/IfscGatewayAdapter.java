package org.egov.dx.adapter.vendor.ifsc;

import org.egov.dx.adapter.vendor.dto.VendorIfscResponse;

/**
 * Port interface (DIP abstraction) for IFSC bank branch lookup providers.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public interface IfscGatewayAdapter {

    /**
     * Queries bank and branch details for the supplied 11-character IFSC code.
     *
     * @param ifsc normalized 11-character IFSC code
     * @return {@link VendorIfscResponse} containing full bank branch metadata or error attributes
     */
    VendorIfscResponse lookupIfsc(String ifsc);

    /**
     * Indicates whether this adapter serves mock/stubbed IFSC data rather than calling a remote gateway.
     *
     * @return {@code true} if backed by mock data, {@code false} for remote gateway adapters
     */
    boolean isMock();

    /**
     * Returns the verification source identifier reported in API responses (e.g. {@code LIVE_RAZORPAY}).
     *
     * @return verification source token
     */
    String source();
}
