package org.upyog.wms.repository.rowmapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import lombok.RequiredArgsConstructor;
import org.egov.tracer.model.CustomException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import org.upyog.wms.web.models.AuditDetails;
import org.upyog.wms.web.models.ModeOfExecution;
import org.upyog.wms.web.models.MoeDocument;
import org.upyog.wms.web.models.Seller;

/** Row mappers for the Mode of Execution header and every child table (one place, one style). */
@Component
@RequiredArgsConstructor
public class ModeOfExecutionRowMapper {

    private final ObjectMapper mapper;

    public RowMapper<ModeOfExecution> header() {
        return (rs, i) -> ModeOfExecution.builder()
                .id(rs.getString("id"))
                .tenantId(rs.getString("tenantid"))
                .applicationNumber(rs.getString("applicationnumber"))
                .actionPlanId(rs.getString("actionplanid"))
                .actionPlanNumber(rs.getString("actionplannumber"))
                .projectId(rs.getString("projectid"))
                .componentId(rs.getString("componentid"))
                .componentNumber(rs.getString("componentnumber"))
                .financialYear(rs.getString("financialyear"))
                .scheme(rs.getString("scheme"))
                .modeOfExecution(rs.getString("modeofexecution"))
                .justification(rs.getString("justification"))
                .executionOfficer(rs.getString("executionofficer"))
                .remarks(rs.getString("remarks"))
                .declarationAccepted(rs.getBoolean("declarationaccepted"))
                // GeM flat columns
                .procurementType(rs.getString("procurementtype"))
                .estimatedValue(rs.getBigDecimal("estimatedvalue"))
                .overageJustification(rs.getString("overagejustification"))
                .gemCategory(rs.getString("gemcategory"))
                .productCategory(rs.getString("productcategory"))
                .subCategory(rs.getString("subcategory"))
                .itemDescription(rs.getString("itemdescription"))
                .quantity(rs.getBigDecimal("quantity"))
                .unit(rs.getString("unit"))
                .unitPrice(rs.getBigDecimal("unitprice"))
                .gstPercent(rs.getBigDecimal("gstpercent"))
                .totalValue(rs.getBigDecimal("totalvalue"))
                .gemarptsRef(rs.getString("gemarptsref"))
                .gemOrderNumber(rs.getString("gemordernumber"))
                .orderDate(rs.getObject("orderdate", Long.class))
                .consigneeDetails(rs.getString("consigneedetails"))
                .deliveryDate(rs.getObject("deliverydate", Long.class))
                .amountPaid(rs.getBigDecimal("amountpaid"))
                .bidType(rs.getString("bidtype"))
                .gemBidNumber(rs.getString("gembidnumber"))
                .scopeOfWork(rs.getString("scopeofwork"))
                .bidPublishDate(rs.getObject("bidpublishdate", Long.class))
                .bidEndDate(rs.getObject("bidenddate", Long.class))
                .bidOpeningDate(rs.getObject("bidopeningdate", Long.class))
                .preBidMeetingDate(rs.getObject("prebidmeetingdate", Long.class))
                .bidValidityDays(rs.getObject("bidvaliditydays", Integer.class))
                .isFreshBid(rs.getString("isfreshbid"))
                .extensionRenewal(rs.getString("extensionrenewal"))
                .extendedPeriodDays(rs.getObject("extendedperioddays", Integer.class))
                .scrapBidJustification(rs.getString("scrapbidjustification"))
                .emdApplicable(rs.getString("emdapplicable"))
                .emdAmount(rs.getBigDecimal("emdamount"))
                .gemContractNumber(rs.getString("gemcontractnumber"))
                .awardDate(rs.getObject("awarddate", Long.class))
                .awardedValue(rs.getBigDecimal("awardedvalue"))
                .contractPeriodDays(rs.getObject("contractperioddays", Integer.class))
                .performanceSecurityAmount(rs.getBigDecimal("performancesecurityamount"))
                .performanceSecurityValidityDays(rs.getObject("performancesecurityvaliditydays", Integer.class))
                .performanceSecurityInstrument(rs.getString("performancesecurityinstrument"))
                .fewBidsJustification(rs.getString("fewbidsjustification"))
                .tieBreakRemark(rs.getString("tiebreakremark"))
                .l1Justification(rs.getString("l1justification"))
                .isActive(rs.getBoolean("isactive"))
                .additionalDetails(json(rs, "additionaldetails"))
                .auditDetails(audit(rs))
                .build();
    }

    public RowMapper<Seller> seller() {
        return (rs, i) -> Seller.builder()
                .id(rs.getString("id"))
                .tenantId(rs.getString("tenantid"))
                .moeId(rs.getString("moeid"))
                .sellerRole(rs.getString("sellerrole"))
                .isSelected(rs.getBoolean("isselected"))
                .sellerName(rs.getString("sellername"))
                .make(rs.getString("make"))
                .unit(rs.getString("unit"))
                .unitPrice(rs.getBigDecimal("unitprice"))
                .gemSellerId(rs.getString("gemsellerid"))
                .technicalStatus(rs.getString("technicalstatus"))
                .disqualificationReason(rs.getString("disqualificationreason"))
                .quotedPrice(rs.getBigDecimal("quotedprice"))
                .gstin(rs.getString("gstin"))
                .pan(rs.getString("pan"))
                .mobile(rs.getString("mobile"))
                .email(rs.getString("email"))
                .vendorAddress(rs.getString("vendoraddress"))
                .isActive(rs.getBoolean("isactive"))
                .additionalDetails(json(rs, "additionaldetails"))
                .auditDetails(audit(rs))
                .build();
    }

    public RowMapper<MoeDocument> document() {
        return (rs, i) -> MoeDocument.builder()
                .id(rs.getString("id"))
                .tenantId(rs.getString("tenantid"))
                .moeId(rs.getString("moeid"))
                .documentType(rs.getString("documenttype"))
                .fileStoreId(rs.getString("filestoreid"))
                .fileName(rs.getString("filename"))
                .documentName(rs.getString("documentname"))
                .isActive(rs.getBoolean("isactive"))
                .auditDetails(audit(rs))
                .build();
    }

    private static AuditDetails audit(ResultSet rs) throws SQLException {
        return AuditDetails.builder()
                .createdBy(rs.getString("createdby"))
                .createdTime(rs.getObject("createdtime", Long.class))
                .lastModifiedBy(rs.getString("lastmodifiedby"))
                .lastModifiedTime(rs.getObject("lastmodifiedtime", Long.class))
                .build();
    }

    private Object json(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        if (value == null) {
            return null;
        }
        try {
            return mapper.readTree(value);
        } catch (JsonProcessingException e) {
            throw new CustomException("WMS_PARSING_ERROR", "Failed to parse " + column + ": " + e.getMessage());
        }
    }
}
