package org.egov.dx.adapter.vendor.voterid;

import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationRequest;
import org.egov.dx.adapter.vendor.dto.VendorVoterIdVerificationResponse;

/**
 * Port interface (DIP abstraction) for Voter ID (EPIC) verification gateway providers.
 *
 * @author UPYOG Team
 * @since 1.0.0
 */
public interface VoterIdGatewayAdapter {

    /**
     * Verifies the supplied Voter ID (EPIC) number against the ECI gateway or mock provider.
     *
     * @param request vendor Voter ID verification request payload
     * @return vendor verification response
     */
    VendorVoterIdVerificationResponse verifyVoterId(VendorVoterIdVerificationRequest request);

    /**
     * Indicates whether this adapter serves local/mock verification data rather than calling a remote gateway.
     *
     * @return {@code true} if backed by mock data, {@code false} for remote gateway adapters
     */
    boolean isMock();

    /**
     * Returns the verification source identifier reported in API responses (e.g. {@code MOCK} or {@code LIVE_ECI}).
     *
     * @return verification source token
     */
    String source();
}
