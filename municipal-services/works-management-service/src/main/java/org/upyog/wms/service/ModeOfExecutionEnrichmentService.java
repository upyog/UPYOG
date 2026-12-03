package org.upyog.wms.service;

import static org.upyog.wms.util.WmsUtil.isBlank;
import static org.upyog.wms.util.WmsUtil.isTrue;
import static org.upyog.wms.util.WmsUtil.nn;
import static org.upyog.wms.util.WmsUtil.userUuid;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.springframework.stereotype.Service;
import org.upyog.wms.config.WmsConfiguration;
import org.upyog.wms.constants.ModeOfExecutionMode;
import org.upyog.wms.constants.SellerRole;
import org.upyog.wms.web.models.AuditDetails;
import org.upyog.wms.web.models.ModeOfExecution;
import org.upyog.wms.web.models.ModeOfExecutionRequest;
import org.upyog.wms.web.models.MoeDocument;
import org.upyog.wms.web.models.Seller;

/**
 * Fills system values on a Mode of Execution: ids, application number, tenant, audit fields,
 * parent-id propagation, auto-L1 isSelected derivation, and total value recalculation.
 * Child lists are never left null after enrichment so egov-persister always receives arrays.
 */
@Service
@RequiredArgsConstructor
public class ModeOfExecutionEnrichmentService {

    private final IdGenService idGenService;
    private final WmsConfiguration config;

    public void enrichCreate(ModeOfExecutionRequest request) {
        ModeOfExecution moe = request.getModeOfExecution();
        RequestInfo requestInfo = request.getRequestInfo();
        long now = System.currentTimeMillis();
        String user = userUuid(requestInfo);
        AuditDetails fresh = AuditDetails.builder().createdBy(user).createdTime(now)
                .lastModifiedBy(user).lastModifiedTime(now).build();

        if (isBlank(moe.getId())) {
            moe.setId(UUID.randomUUID().toString());
        }
        if (isBlank(moe.getApplicationNumber())) {
            moe.setApplicationNumber(idGenService.generateOne(requestInfo, moe.getTenantId(),
                    config.getMoeApplicationNumberIdName()));
        }
        if (moe.getIsActive() == null) {
            moe.setIsActive(true);
        }
        moe.setDeclarationAccepted(isTrue(moe.getDeclarationAccepted()));
        moe.setAuditDetails(fresh);

        enrichChildren(moe, user, now, true);
        recalculateDerived(moe);
    }

    public void enrichUpdate(ModeOfExecutionRequest request, ModeOfExecution existing) {
        ModeOfExecution incoming = request.getModeOfExecution();
        long now = System.currentTimeMillis();
        String user = userUuid(request.getRequestInfo());

        incoming.setId(existing.getId());
        incoming.setApplicationNumber(existing.getApplicationNumber());
        incoming.setIsActive(isTrue(incoming.getIsActive()) || incoming.getIsActive() == null
                ? Boolean.TRUE : incoming.getIsActive());
        incoming.setDeclarationAccepted(isTrue(incoming.getDeclarationAccepted()));

        AuditDetails old = existing.getAuditDetails();
        incoming.setAuditDetails(AuditDetails.builder()
                .createdBy(old == null ? user : old.getCreatedBy())
                .createdTime(old == null ? now : old.getCreatedTime())
                .lastModifiedBy(user).lastModifiedTime(now).build());

        enrichChildren(incoming, user, now, false);
        recalculateDerived(incoming);
    }

    private void enrichChildren(ModeOfExecution moe, String user, long now, boolean onCreate) {
        List<Seller> sellers = new ArrayList<>(nn(moe.getSellers()));
        for (Seller s : sellers) {
            if (isBlank(s.getId())) {
                s.setId(UUID.randomUUID().toString());
            }
            s.setMoeId(moe.getId());
            s.setTenantId(moe.getTenantId());
            if (s.getIsActive() == null) {
                s.setIsActive(true);
            }
            s.setAuditDetails(audit(s.getAuditDetails(), user, now, onCreate));
        }
        moe.setSellers(sellers);

        List<MoeDocument> docs = new ArrayList<>(nn(moe.getDocuments()));
        for (MoeDocument d : docs) {
            if (isBlank(d.getId())) {
                d.setId(UUID.randomUUID().toString());
            }
            d.setMoeId(moe.getId());
            d.setTenantId(moe.getTenantId());
            if (d.getIsActive() == null) {
                d.setIsActive(true);
            }
            d.setAuditDetails(audit(d.getAuditDetails(), user, now, onCreate));
        }
        moe.setDocuments(docs);
    }

    /**
     * Derived fields that the server owns, not the client:
     *  - totalValue = quantity x unitPrice x (1 + gst/100), rounded to 2dp
     *  - only the SELECTED vendor row carries isSelected=true; comparison/bidder L1 is derived by price
     */
    private void recalculateDerived(ModeOfExecution moe) {
        if (!ModeOfExecutionMode.GEM.name().equalsIgnoreCase(moe.getModeOfExecution())) {
            return;
        }
        if (moe.getQuantity() != null && moe.getUnitPrice() != null) {
            BigDecimal gst = moe.getGstPercent() == null ? BigDecimal.ZERO : moe.getGstPercent();
            BigDecimal factor = BigDecimal.ONE.add(gst.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
            BigDecimal total = moe.getQuantity().multiply(moe.getUnitPrice()).multiply(factor)
                    .setScale(2, RoundingMode.HALF_UP);
            moe.setTotalValue(total);
        }
        List<Seller> sellers = nn(moe.getSellers());
        // DB permits exactly one selected child. COMPARED/BIDDER rows never carry the final-selection flag.
        sellers.forEach(s -> {
            if (!SellerRole.SELECTED.name().equals(s.getSellerRole())) {
                s.setIsSelected(false);
            } else {
                s.setIsSelected(true);
            }
        });
    }

    private AuditDetails audit(AuditDetails old, String user, long now, boolean onCreate) {
        if (onCreate || old == null) {
            return AuditDetails.builder().createdBy(user).createdTime(now)
                    .lastModifiedBy(user).lastModifiedTime(now).build();
        }
        return AuditDetails.builder()
                .createdBy(Objects.requireNonNullElse(old.getCreatedBy(), user))
                .createdTime(Objects.requireNonNullElse(old.getCreatedTime(), now))
                .lastModifiedBy(user).lastModifiedTime(now).build();
    }
}
