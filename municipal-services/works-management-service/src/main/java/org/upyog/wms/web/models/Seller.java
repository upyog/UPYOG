package org.upyog.wms.web.models;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Unified seller row attached to a Mode of Execution.
 * {@link #sellerRole} discriminates the three roles (COMPARED / BIDDER / SELECTED);
 * {@link #isSelected} is true only on the single awarded-vendor row.
 * Bean validation stays lightweight here; role-specific mandatory rules run in ModeOfExecutionValidator.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Seller {

    @Size(max = 64)
    private String id;

    @Size(max = 64)
    private String tenantId;

    @Size(max = 64)
    private String moeId;

    /** COMPARED | BIDDER | SELECTED (see {@link org.upyog.wms.constants.SellerRole}). */
    @Size(max = 16)
    private String sellerRole;

    private Boolean isSelected;

    @Size(max = 256)
    private String sellerName;

    // COMPARED (L1 purchase)
    @Size(max = 256)
    private String make;

    @Size(max = 32)
    private String unit;

    @DecimalMin(value = "0.00", message = "unitPrice must not be negative")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal unitPrice;

    // Common to BIDDER / SELECTED
    @Size(max = 64)
    private String gemSellerId;

    // BIDDER
    @Size(max = 16)
    private String technicalStatus;

    @Size(max = 2000)
    private String disqualificationReason;

    @DecimalMin(value = "0.00", message = "quotedPrice must not be negative")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal quotedPrice;

    // SELECTED vendor details
    @Size(max = 15)
    private String gstin;

    @Size(max = 10)
    private String pan;

    @Size(max = 16)
    private String mobile;

    @Size(max = 128)
    private String email;

    @Size(max = 2000)
    private String vendorAddress;

    private Boolean isActive;

    private Object additionalDetails;

    private AuditDetails auditDetails;
}
