package org.upyog.wms.service;

import static org.upyog.wms.util.WmsUtil.isBlank;
import static org.upyog.wms.util.WmsUtil.nn;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.tracer.model.CustomException;
import org.springframework.stereotype.Service;
import org.upyog.wms.config.WmsConfiguration;
import org.upyog.wms.constants.ErrorCodes;
import org.upyog.wms.kafka.Producer;
import org.upyog.wms.repository.ModeOfExecutionRepository;
import org.upyog.wms.repository.ModeOfExecutionRepository.SearchResult;
import org.upyog.wms.validator.ModeOfExecutionValidator;
import org.upyog.wms.validator.ModeOfExecutionValidator.Thresholds;
import org.upyog.wms.web.models.ModeOfExecution;
import org.upyog.wms.web.models.ModeOfExecutionRequest;
import org.upyog.wms.web.models.ModeOfExecutionSearchCriteria;

/**
 * Orchestrates _create, _update and _search for Mode of Execution.
 * Order on every write: validate -> enrich -> publish to Kafka (egov-persister).
 * No approval workflow: _create / _update both save the submitted record directly.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModeOfExecutionService {

    private final ModeOfExecutionValidator validator;
    private final ModeOfExecutionEnrichmentService enrichmentService;
    private final ModeOfExecutionRepository repository;
    private final Producer producer;
    private final WmsConfiguration config;

    public ModeOfExecution create(ModeOfExecutionRequest request) {
        // MDMS thresholds would be loaded here per state tenant; using defaults for Phase 2 cut.
        Thresholds thresholds = Thresholds.defaults();
        validator.validateCreate(request, thresholds);
        enrichmentService.enrichCreate(request);
        ModeOfExecution moe = request.getModeOfExecution();
        producer.push(config.getSaveMoeTopic(), request);
        log.info("MoE created: appNo={} componentNumber={} mode={} procurementType={} tenantId={}",
                moe.getApplicationNumber(), moe.getComponentNumber(), moe.getModeOfExecution(),
                moe.getProcurementType(), moe.getTenantId());
        return moe;
    }

    public ModeOfExecution update(ModeOfExecutionRequest request) {
        ModeOfExecution incoming = request.getModeOfExecution();
        if (incoming == null || isBlank(incoming.getId())) {
            throw new CustomException(ErrorCodes.MOE_NOT_FOUND,
                    "ModeOfExecution.id is mandatory on _update.");
        }
        ModeOfExecution existing = loadOne(incoming.getTenantId(), incoming.getId());
        Thresholds thresholds = Thresholds.defaults();
        validator.validateUpdate(request, existing, thresholds);
        enrichmentService.enrichUpdate(request, existing);
        producer.push(config.getUpdateMoeTopic(), request);
        log.info("MoE updated: appNo={} componentNumber={} tenantId={}",
                incoming.getApplicationNumber(), incoming.getComponentNumber(), incoming.getTenantId());
        return incoming;
    }

    public SearchResult search(ModeOfExecutionSearchCriteria criteria) {
        validator.validateSearch(criteria);
        boolean withChildren = Boolean.TRUE.equals(criteria.getWithChildren());
        SearchResult result = repository.search(criteria, withChildren);
        log.debug("MoE search tenantId={} returned={} total={} withChildren={}",
                criteria.getTenantId(), result.modeOfExecutions().size(), result.totalCount(), withChildren);
        return result;
    }

    private ModeOfExecution loadOne(String tenantId, String id) {
        ModeOfExecutionSearchCriteria criteria = ModeOfExecutionSearchCriteria.builder()
                .tenantId(tenantId)
                .ids(List.of(id))
                .limit(1)
                .offset(0)
                .build();
        SearchResult result = repository.search(criteria, true);
        List<ModeOfExecution> rows = nn(result.modeOfExecutions());
        if (rows.isEmpty()) {
            throw new CustomException(ErrorCodes.MOE_NOT_FOUND,
                    "No Mode of Execution record found for id " + id + ".");
        }
        return rows.get(0);
    }
}
