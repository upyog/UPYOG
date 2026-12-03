package org.upyog.wms.web.models.mdms;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

public record ModeExecutionMdmsData(
        Set<String> modes,
        Set<String> procurementTypes,
        Map<String, Map<String, Set<String>>> gemCategories,
        Set<String> units,
        Set<String> bidTypes,
        Set<String> performanceSecurityInstruments,
        Set<String> executionOfficers,
        Set<String> bidderTechnicalStatuses,
        Map<String, DocumentRule> documentRules,
        Config config) {

    public record DocumentRule(String code, Set<String> procurementTypes, boolean required) {
    }

    public record Config(long directPurchaseLimit, long l1PurchaseLimit,
                         boolean bidAllowedAtAnyValue, int minimumL1SellerCount,
                         int minimumBidderCount, int minimumQualifiedBidderCount,
                         int minimumBidPeriodDays, int minimumBidValidityDays,
                         int maximumBidValidityDays, Set<BigDecimal> allowedGstPercentages,
                         int maximumDocuments, int maximumDocumentSizeMb,
                         boolean performanceSecurityRequired, boolean allowManualSellerBidderEntry) {
    }
}
