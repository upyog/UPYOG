package org.upyog.wms.web.controllers;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.upyog.wms.repository.ModeOfExecutionRepository.SearchResult;
import org.upyog.wms.service.ModeOfExecutionService;
import org.upyog.wms.util.ResponseInfoFactory;
import org.upyog.wms.web.models.ModeOfExecution;
import org.upyog.wms.web.models.ModeOfExecutionRequest;
import org.upyog.wms.web.models.ModeOfExecutionResponse;
import org.upyog.wms.web.models.ModeOfExecutionSearchCriteria;
import org.upyog.wms.web.models.Pagination;
import org.upyog.wms.web.models.RequestInfoWrapper;

@RestController
@RequestMapping("/mode-of-execution/v1")
@RequiredArgsConstructor
public class ModeOfExecutionController {

    private final ModeOfExecutionService modeOfExecutionService;
    private final ResponseInfoFactory responseInfoFactory;

    /** Save a Mode of Execution for an approved Action Plan component. There is no approval workflow. */
    @PostMapping("/_create")
    public ResponseEntity<ModeOfExecutionResponse> create(@Valid @RequestBody ModeOfExecutionRequest request) {
        ModeOfExecution saved = modeOfExecutionService.create(request);
        ModeOfExecutionResponse response = ModeOfExecutionResponse.builder()
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .modeOfExecutions(List.of(saved))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** Correct a previously saved Mode of Execution. Same validation rules as _create. */
    @PostMapping("/_update")
    public ResponseEntity<ModeOfExecutionResponse> update(@Valid @RequestBody ModeOfExecutionRequest request) {
        ModeOfExecution updated = modeOfExecutionService.update(request);
        ModeOfExecutionResponse response = ModeOfExecutionResponse.builder()
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(request.getRequestInfo(), true))
                .modeOfExecutions(List.of(updated))
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/_search")
    public ResponseEntity<ModeOfExecutionResponse> search(@Valid @RequestBody RequestInfoWrapper requestInfoWrapper,
                                                          @Valid @ModelAttribute ModeOfExecutionSearchCriteria criteria) {
        SearchResult result = modeOfExecutionService.search(criteria);
        ModeOfExecutionResponse response = ModeOfExecutionResponse.builder()
                .responseInfo(responseInfoFactory.createResponseInfoFromRequestInfo(
                        requestInfoWrapper.getRequestInfo(), true))
                .modeOfExecutions(result.modeOfExecutions())
                .pagination(Pagination.builder()
                        .limit(criteria.getLimit())
                        .offset(criteria.getOffset() == null ? 0 : criteria.getOffset())
                        .totalCount(result.totalCount())
                        .sortBy(criteria.getSortBy() == null ? "createdTime" : criteria.getSortBy())
                        .sortOrder(criteria.getSortOrder() == null ? "DESC" : criteria.getSortOrder().toUpperCase())
                        .build())
                .build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
