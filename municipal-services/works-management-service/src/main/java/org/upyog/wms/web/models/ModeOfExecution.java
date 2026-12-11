package org.upyog.wms.web.models;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mode of Execution record for one approved Action Plan component.
 *
 * <p>One row per component. Only one active (isActive=true) row is allowed per component at a time
 * (FR-GEM-01, enforced by a partial unique index on tenant_id + component_number).
 *
 * <p>Bean validation here covers shape only (sizes, formats, no negatives). Mandatory /
 * conditional / cross-field rules run in ModeOfExecutionValidator on every _create and _update.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModeOfExecution {

    @Size(max = 64)
    private String id;

    @NotBlank
    @Size(max = 64)
    private String tenantId;

    @Size(max = 64)
    private String applicationNumber;

    // ---- Link to Action Plan Component (Section 1) ----
    @NotBlank
    @Size(max = 64)
    private String actionPlanId;

    @NotBlank
    @Size(max = 64)
    private String actionPlanNumber;

    @Pattern(regexp = "^[A-Za-z0-9]{1,12}$", message = "projectId must be alphanumeric, up to 12 characters")
    private String projectId;

    @NotBlank
    @Size(max = 64)
    private String componentId;

    @NotBlank
    @Size(max = 64)
    private String componentNumber;

    @NotBlank
    @Size(max = 16)
    private String financialYear;

    @Size(max = 64)
    private String scheme;

    // ---- Mode (Section 2 core) ----
    /** KPPP | GEM | QUOTATION | DIRECT_ENTRUSTMENT | MANUAL_TENDER. */
    @Size(max = 32)
    private String modeOfExecution;

    @Size(max = 4000)
    private String justification;

    @Size(max = 256)
    private String executionOfficer;

    @Size(max = 4000)
    private String remarks;

    private Boolean declarationAccepted;

    // ---- GeM detail (flat; populated only when modeOfExecution = GEM) ----
    /** DP | L1 | BID. */
    @Size(max = 16)
    private String procurementType;

    @DecimalMin(value = "0.00", message = "estimatedValue must not be negative")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal estimatedValue;

    /** Mandatory when {@link #estimatedValue} exceeds the component's Approved Amount. */
    @Size(max = 4000)
    private String overageJustification;

    // Item block (DP, L1)
    @Size(max = 16)
    private String gemCategory;

    @Size(max = 128)
    private String productCategory;

    @Size(max = 128)
    private String subCategory;

    @Size(max = 1000)
    private String itemDescription;

    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal quantity;

    @Size(max = 32)
    private String unit;

    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal unitPrice;

    @DecimalMin(value = "0.00")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal gstPercent;

    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal totalValue;

    // Order block (DP, L1)
    @Size(max = 64)
    private String gemarptsRef;

    @Size(max = 32)
    private String gemOrderNumber;

    private Long orderDate;

    @Size(max = 2000)
    private String consigneeDetails;

    private Long deliveryDate;

    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal amountPaid;

    // Bid block
    @Size(max = 16)
    private String bidType;

    @Size(max = 64)
    private String gemBidNumber;

    @Size(max = 2000)
    private String scopeOfWork;

    private Long bidPublishDate;

    private Long bidEndDate;

    private Long bidOpeningDate;

    private Long preBidMeetingDate;

    @Min(0)
    private Integer bidValidityDays;

    /** TRUE = Fresh Bid; FALSE = Scrap Bid. Drives which fields below are mandatory. */
    private Boolean isFreshBid;

    /** Scrap Bid only. TRUE = requires {@link #extendedPeriodDays}. */
    private Boolean extensionRenewal;

    /** Scrap Bid only. Mandatory when {@link #extensionRenewal} is TRUE. */
    @Min(1)
    private Integer extendedPeriodDays;

    /** Scrap Bid only. Mandatory on the Scrap Bid flow. */
    @Size(max = 4000)
    private String scrapBidJustification;

    /** Yes | No. */
    @Size(max = 8)
    private String emdApplicable;

    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal emdAmount;

    // Bid award
    @Size(max = 64)
    private String gemContractNumber;

    private Long awardDate;

    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal awardedValue;

    @Min(0)
    private Integer contractPeriodDays;

    // Performance security
    @DecimalMin(value = "0.00")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal performanceSecurityAmount;

    @Min(0)
    private Integer performanceSecurityValidityDays;

    @Size(max = 64)
    private String performanceSecurityInstrument;

    @Size(max = 4000)
    private String fewBidsJustification;

    @Size(max = 4000)
    private String tieBreakRemark;

    @Size(max = 4000)
    private String l1Justification;

    // ---- Children ----
    @Valid
    private List<Seller> sellers;

    @Valid
    private List<MoeDocument> documents;

    private Boolean isActive;

    private Object additionalDetails;

    private AuditDetails auditDetails;
}
