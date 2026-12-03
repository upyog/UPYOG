package org.upyog.wms.service;

import static org.upyog.wms.constants.WmsConstants.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.StreamSupport;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Service;
import org.upyog.wms.config.WmsConfiguration;
import org.upyog.wms.constants.ErrorCodes;
import org.upyog.wms.repository.ServiceRequestRepository;
import org.upyog.wms.util.WmsUtil;
import org.upyog.wms.web.models.mdms.ActionPlanConfig;
import org.upyog.wms.web.models.mdms.DocumentTypeConfig;
import org.upyog.wms.web.models.mdms.MasterDetail;
import org.upyog.wms.web.models.mdms.MdmsCriteria;
import org.upyog.wms.web.models.mdms.MdmsCriteriaReq;
import org.upyog.wms.web.models.mdms.MdmsData;
import org.upyog.wms.web.models.mdms.ModuleDetail;
import org.upyog.wms.web.models.mdms.ModeExecutionMdmsData;
import org.upyog.wms.web.models.mdms.ModeExecutionMdmsData.Config;
import org.upyog.wms.web.models.mdms.ModeExecutionMdmsData.DocumentRule;
import org.upyog.wms.constants.MoeConstants;

/**
 * Loads all WorksManagement masters in ONE MDMS call and keeps the parsed result per state tenant for a
 * short time (wms.mdms.cache.ttl-seconds). Master data changes rarely, so this removes an HTTP round trip
 * from almost every request.
 */
@Slf4j
@Service
public class MdmsService {

    private static final List<String> MASTERS = List.of(
            MASTER_PURPOSE, MASTER_TYPE_OF_WORK, MASTER_WORK_CATEGORY,
            MASTER_RECOMMENDED_BY, MASTER_GOVERNMENT_GRANT, MASTER_OWN_SOURCE_REVENUE,
            MASTER_COMPONENT_CATEGORY, MASTER_DOCUMENT_TYPE, MASTER_APPROVING_DEPARTMENT,
            MASTER_ACTION_PLAN_CONFIG, MASTER_SCHEME, MASTER_DISTRICT,
            MoeConstants.MDMS_MASTER_MODE, MoeConstants.MDMS_MASTER_PROC_TYPE,
            MoeConstants.MDMS_MASTER_GEM_CATEGORY, MoeConstants.MDMS_MASTER_UNIT,
            MoeConstants.MDMS_MASTER_GST, MoeConstants.MDMS_MASTER_BID_TYPE,
            MoeConstants.MDMS_MASTER_PS_INSTRUMENT, MoeConstants.MDMS_MASTER_DOC_TYPE,
            MoeConstants.MDMS_MASTER_EXECUTION_OFFICER, MoeConstants.MDMS_MASTER_BIDDER_STATUS,
            MoeConstants.MDMS_MASTER_CONFIG);

    private record CacheEntry(MdmsData data, long expiresAt) {
        boolean isValid(long now) {
            return now < expiresAt;
        }
    }

    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final ServiceRequestRepository serviceRequestRepository;
    private final WmsConfiguration config;

    public MdmsService(ServiceRequestRepository serviceRequestRepository, WmsConfiguration config) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.config = config;
    }

    public MdmsData getMasterData(RequestInfo requestInfo, String tenantId) {
        String stateTenant = WmsUtil.stateLevelTenant(tenantId);
        long ttlMillis = config.getMdmsCacheTtlSeconds() * 1000L;
        long now = System.currentTimeMillis();
        if (ttlMillis > 0) {
            CacheEntry entry = cache.get(stateTenant);
            if (entry != null && entry.isValid(now)) {
                return entry.data();
            }
        }
        MdmsData data = parse(fetch(requestInfo, stateTenant), stateTenant);
        if (ttlMillis > 0) {
            cache.put(stateTenant, new CacheEntry(data, now + ttlMillis));
        }
        return data;
    }

    public void evict(String tenantId) {
        cache.remove(WmsUtil.stateLevelTenant(tenantId));
    }

    private JsonNode fetch(RequestInfo requestInfo, String stateTenant) {
        MdmsCriteriaReq request = MdmsCriteriaReq.builder()
                .requestInfo(requestInfo)
                .mdmsCriteria(MdmsCriteria.builder()
                        .tenantId(stateTenant)
                        .moduleDetails(List.of(
                                moduleDetail(MDMS_MODULE, MASTERS),
                                moduleDetail(FINANCE_MODULE, List.of(MASTER_SCHEME)),
                                moduleDetail(EGF_MASTER_MODULE, List.of(MASTER_FINANCIAL_YEAR)),
                                moduleDetail(TENANT_MODULE, List.of(MASTER_TENANTS))))
                        .build())
                .build();
        JsonNode response = serviceRequestRepository.post(config.getMdmsHost() + config.getMdmsSearchPath(),
                request, JsonNode.class);
        JsonNode mdmsRes = response == null ? null : response.path("MdmsRes");
        JsonNode works = mdmsRes == null ? null : mdmsRes.path(MDMS_MODULE);
        if (works == null || works.isMissingNode() || works.isEmpty()) {
            throw new CustomException(ErrorCodes.CONFIG_MISSING,
                    "MDMS module " + MDMS_MODULE + " is not configured for tenant " + stateTenant);
        }
        return mdmsRes;
    }

    private static ModuleDetail moduleDetail(String moduleName, List<String> masterNames) {
        return ModuleDetail.builder()
                .moduleName(moduleName)
                .masterDetails(masterNames.stream()
                        .map(name -> MasterDetail.builder().name(name).build())
                        .toList())
                .build();
    }

    MdmsData parse(JsonNode mdmsRes, String stateTenant) {
        JsonNode works = mdmsRes.path(MDMS_MODULE);
        JsonNode tenant = mdmsRes.path(TENANT_MODULE);

        Set<String> financialYears = new HashSet<>();
        active(mdmsRes.path(EGF_MASTER_MODULE).path(MASTER_FINANCIAL_YEAR)).stream()
                .filter(year -> MDMS_MODULE.equals(year.path("module").asText()))
                .forEach(year -> financialYears.add(year.path("code").asText()));

        Map<String, Set<String>> schemes = new LinkedHashMap<>();
        JsonNode financeSchemes = mdmsRes.path(FINANCE_MODULE).path(MASTER_SCHEME);
        JsonNode schemeMaster = financeSchemes.isArray() && !financeSchemes.isEmpty()
                ? financeSchemes
                : works.path(MASTER_SCHEME);
        active(schemeMaster)
                .forEach(scheme -> schemes.put(scheme.path("code").asText(),
                        codes(scheme.path("subSchemes"))));

        Map<String, Set<String>> categories = new LinkedHashMap<>();
        active(works.path(MASTER_COMPONENT_CATEGORY))
                .forEach(category -> categories.put(category.path("code").asText(),
                        codes(category.path("subCategories"))));

        Map<String, DocumentTypeConfig> documentTypes = new LinkedHashMap<>();
        active(works.path(MASTER_DOCUMENT_TYPE)).forEach(document ->
                documentTypes.put(document.path("code").asText(),
                        new DocumentTypeConfig(
                                document.path("code").asText(),
                                document.path("owner").asText(DOC_OWNER_ACTION_PLAN),
                                document.path("required").asBoolean(false),
                                document.path("supporting").asBoolean(false))));

        Set<String> states = new HashSet<>();
        active(tenant.path(MASTER_TENANTS)).forEach(entry -> {
            String code = entry.path("code").asText();
            if (stateTenant.equalsIgnoreCase(code)) {
                states.add(code.toUpperCase(Locale.ROOT));
            }
        });

        Map<String, String> districts = new LinkedHashMap<>();
        active(works.path(MASTER_DISTRICT))
                .forEach(district -> districts.put(district.path("code").asText(),
                        district.path("stateCode").asText()));

        return new MdmsData(
                Set.copyOf(financialYears),
                codes(works.path(MASTER_PURPOSE)),
                codes(works.path(MASTER_TYPE_OF_WORK)),
                codes(works.path(MASTER_WORK_CATEGORY)),
                codes(works.path(MASTER_RECOMMENDED_BY)),
                Map.copyOf(schemes),
                codes(works.path(MASTER_GOVERNMENT_GRANT)),
                codes(works.path(MASTER_OWN_SOURCE_REVENUE)),
                Map.copyOf(categories),
                Map.copyOf(documentTypes),
                codes(works.path(MASTER_APPROVING_DEPARTMENT)),
                Set.copyOf(states),
                Map.copyOf(districts),
                parseConfig(works.path(MASTER_ACTION_PLAN_CONFIG)),
                parseModeExecution(works));
    }

    ModeExecutionMdmsData parseModeExecution(JsonNode works) {
        Map<String, Map<String, Set<String>>> categories = new LinkedHashMap<>();
        active(works.path(MoeConstants.MDMS_MASTER_GEM_CATEGORY)).forEach(category -> {
            Map<String, Set<String>> products = new LinkedHashMap<>();
            active(category.path("categories")).forEach(product ->
                    products.put(product.path("code").asText(), codes(product.path("subCategories"))));
            categories.put(category.path("code").asText(), Map.copyOf(products));
        });

        Map<String, DocumentRule> documentRules = new LinkedHashMap<>();
        active(works.path(MoeConstants.MDMS_MASTER_DOC_TYPE)).forEach(document -> {
            String code = document.path("code").asText();
            documentRules.put(code, new DocumentRule(code,
                    texts(document.path("procurementTypes")), document.path("required").asBoolean(false)));
        });

        Config defaults = defaultModeExecutionConfig(
                decimalCodes(works.path(MoeConstants.MDMS_MASTER_GST)));
        JsonNode configs = works.path(MoeConstants.MDMS_MASTER_CONFIG);
        JsonNode c = active(configs).stream().findFirst().orElse(null);
        Config parsed = c == null ? defaults : new Config(
                longValue(c, "directPurchaseLimit", defaults.directPurchaseLimit()),
                longValue(c, "l1PurchaseLimit", defaults.l1PurchaseLimit()),
                booleanValue(c, "bidAllowedAtAnyValue", defaults.bidAllowedAtAnyValue()),
                intValue(c, "minimumL1SellerCount", defaults.minimumL1SellerCount()),
                intValue(c, "minimumBidderCount", defaults.minimumBidderCount()),
                intValue(c, "minimumQualifiedBidderCount", defaults.minimumQualifiedBidderCount()),
                intValue(c, "minimumBidPeriodDays", defaults.minimumBidPeriodDays()),
                intValue(c, "minimumBidValidityDays", defaults.minimumBidValidityDays()),
                intValue(c, "maximumBidValidityDays", defaults.maximumBidValidityDays()),
                decimalSet(c, "allowedGstPercentages", defaults.allowedGstPercentages()),
                intValue(c, "maximumDocuments", defaults.maximumDocuments()),
                intValue(c, "maximumDocumentSizeMb", defaults.maximumDocumentSizeMb()),
                booleanValue(c, "performanceSecurityRequired", defaults.performanceSecurityRequired()),
                booleanValue(c, "allowManualSellerBidderEntry", defaults.allowManualSellerBidderEntry()));

        return new ModeExecutionMdmsData(
                codes(works.path(MoeConstants.MDMS_MASTER_MODE)),
                codes(works.path(MoeConstants.MDMS_MASTER_PROC_TYPE)),
                Map.copyOf(categories), codes(works.path(MoeConstants.MDMS_MASTER_UNIT)),
                codes(works.path(MoeConstants.MDMS_MASTER_BID_TYPE)),
                codes(works.path(MoeConstants.MDMS_MASTER_PS_INSTRUMENT)),
                codes(works.path(MoeConstants.MDMS_MASTER_EXECUTION_OFFICER)),
                codes(works.path(MoeConstants.MDMS_MASTER_BIDDER_STATUS)),
                Map.copyOf(documentRules), parsed);
    }

    private static Config defaultModeExecutionConfig(Set<java.math.BigDecimal> gstPercentages) {
        return new Config(MoeConstants.DEFAULT_DP_LIMIT, MoeConstants.DEFAULT_L1_LIMIT, true,
                MoeConstants.DEFAULT_MIN_SELLERS, 3, 1, MoeConstants.DEFAULT_MIN_BID_DAYS,
                30, 180, gstPercentages, MoeConstants.DEFAULT_MAX_DOCS_PER_TYPE,
                MoeConstants.DEFAULT_MAX_DOC_MB, false, true);
    }

    private static long longValue(JsonNode node, String field, long defaultValue) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return defaultValue;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 0) {
            throw invalidMdmsValue(field);
        }
        return value.longValue();
    }

    private static int intValue(JsonNode node, String field, int defaultValue) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return defaultValue;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0) {
            throw invalidMdmsValue(field);
        }
        return value.intValue();
    }

    private static boolean booleanValue(JsonNode node, String field, boolean defaultValue) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return defaultValue;
        }
        if (!value.isBoolean()) {
            throw invalidMdmsValue(field);
        }
        return value.booleanValue();
    }

    private static CustomException invalidMdmsValue(String field) {
        return new CustomException(ErrorCodes.CONFIG_MISSING, "Invalid MDMS value for " + field);
    }

    private static Set<java.math.BigDecimal> decimalCodes(JsonNode array) {
        Set<java.math.BigDecimal> values = new HashSet<>();
        active(array).forEach(n -> {
            String code = n.path("code").asText();
            try {
                java.math.BigDecimal value = new java.math.BigDecimal(code);
                if (value.signum() < 0) {
                    throw invalidGstPercentage(code);
                }
                values.add(value);
            } catch (NumberFormatException e) {
                throw invalidGstPercentage(code);
            }
        });
        return Set.copyOf(values);
    }

    private static Set<java.math.BigDecimal> decimalSet(JsonNode node, String field,
                                                         Set<java.math.BigDecimal> defaults) {
        JsonNode array = node.get(field);
        if (array == null || array.isNull()) {
            return defaults;
        }
        if (!array.isArray()) {
            throw invalidMdmsValue(field);
        }
        Set<java.math.BigDecimal> values = new HashSet<>();
        array.forEach(n -> {
            if (!n.isNumber() || n.decimalValue().signum() < 0) {
                throw invalidGstPercentage(n.toString());
            }
            values.add(n.decimalValue());
        });
        return Set.copyOf(values);
    }

    private static CustomException invalidGstPercentage(String value) {
        return new CustomException(ErrorCodes.CONFIG_MISSING,
                "Invalid GST percentage configured in MDMS: " + value);
    }

    private ActionPlanConfig parseConfig(JsonNode node) {
        ActionPlanConfig d = ActionPlanConfig.defaults();
        if (!node.isArray() || node.isEmpty()) {
            log.warn("MDMS ActionPlanConfig missing, FRS defaults are used");
            return d;
        }
        JsonNode c = node.get(0);
        Set<String> senior = c.has("seniorApprovalFundSources")
                ? texts(c.get("seniorApprovalFundSources"))
                : d.seniorApprovalFundSources();
        return new ActionPlanConfig(
                c.path("verificationRequired").asBoolean(d.verificationRequired()),
                senior,
                c.path("makerCheckerSeparation").asBoolean(d.makerCheckerSeparation()),
                c.path("fullAllocationRequired").asBoolean(d.fullAllocationRequired()),
                c.path("enforceComponentCount").asBoolean(d.enforceComponentCount()),
                c.path("technicalSanctionRequired").asBoolean(d.technicalSanctionRequired()),
                c.path("maxSupportingDocuments").asInt(d.maxSupportingDocuments()),
                c.hasNonNull("workflowEnabled") ? c.get("workflowEnabled").asBoolean() : null);
    }

    /** Master entries that are not switched off (active missing = active). */
    private static List<JsonNode> active(JsonNode array) {
        if (array == null || !array.isArray()) {
            return List.of();
        }
        return StreamSupport.stream(array.spliterator(), false)
                .filter(n -> n.path("active").asBoolean(true))
                .toList();
    }

    private static Set<String> texts(JsonNode array) {
        if (array == null || !array.isArray()) {
            return Set.of();
        }
        Set<String> values = new HashSet<>();
        array.forEach(n -> values.add(n.asText()));
        return Set.copyOf(values);
    }

    private static Set<String> codes(JsonNode array) {
        Set<String> codes = new HashSet<>();
        active(array).forEach(n -> {
            JsonNode codeNode = n.get("code");
            if (codeNode == null || !codeNode.isTextual() || codeNode.asText().isBlank()) {
                throw new CustomException(ErrorCodes.CONFIG_MISSING,
                        "Invalid or missing code in MDMS master");
            }
            codes.add(codeNode.asText());
        });
        return Set.copyOf(codes);
    }
}
