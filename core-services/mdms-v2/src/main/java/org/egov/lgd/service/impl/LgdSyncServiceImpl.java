package org.egov.lgd.service.impl;

import java.util.List;

import org.egov.infra.mdms.config.ApplicationConfig;
import org.egov.infra.mdms.producer.Producer;
import org.egov.lgd.model.LgdDistrictDto;
import org.egov.lgd.model.LgdRequest;
import org.egov.lgd.model.LgdSearchCriteria;
import org.egov.lgd.model.LgdStateDto;
import org.egov.lgd.model.LgdUlbDto;
import org.egov.lgd.repository.LgdRepository;
import org.egov.lgd.service.LgdSyncService;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service
@RequiredArgsConstructor
public class LgdSyncServiceImpl implements LgdSyncService {
	private final RestTemplate restTemplate;
	private final ObjectMapper objectMapper;
	private final Producer producer;
	private final LgdRepository lgdRepository;
	private ApplicationConfig config;
	

	public int syncStates() {
		return fetchAndPublish(config.getBaseUrl() + "/states/v1/status/active", LgdStateDto.class, config.getStateTopic());
	}

	public int syncDistricts() {
		return fetchAndPublish(config.getBaseUrl() + "/districts/v1/status/active", LgdDistrictDto.class, config.getDistrictTopic());
	}

	public int syncUlbs(int stateCode, int page) {
		if (stateCode <= 0 || page <= 0)
			throw new IllegalArgumentException("stateCode and page must be positive");
		return fetchAndPublish(
				config.getBaseUrl() + "/state/" + stateCode + "/localbodies/v1/status/active/category/U/page/" + page,
				LgdUlbDto.class, config.getUlbTopic());
	}
	
	/**
     * Synchronizes all ULB pages for a state.
     */
    
	@Override
	public int syncAllUlbs() {
		List<LgdStateDto> states = lgdRepository.searchStates(null);
		
		if (states.isEmpty()) {
			log.warn("No LGD states found in database");
			return 0;
		}

		int totalCount = 0;

		for (LgdStateDto state : states) {

			if (!Boolean.TRUE.equals(state.getIsActive())) {
				continue;
			}

			Integer stateCode = state.getStateCode();

			if (stateCode == null || stateCode <= 0) {
				continue;
			}

			try {
				int count = syncAllUlbsForState(stateCode);

				totalCount += count;

				log.info("ULB sync completed for stateCode={}, count={}", stateCode, count);

			} catch (Exception e) {
				log.error("ULB sync failed for stateCode={}", stateCode, e);
			}
		}

		log.info("Total ULB records published: {}", totalCount);

		return totalCount;
	}
	
	@Override
	public int syncAllUlbsForState(int stateCode) {

	    int total = 0;

	    for (int page = 1; page <= 1000; page++) {

	        int count = syncUlbs(stateCode, page);

	        if (count == 0) {
	            return total;
	        }

	        total += count;
	    }

	    throw new IllegalStateException(
	            "Maximum ULB pages exceeded for stateCode="
	                    + stateCode
	    );
	}

	private <T> int fetchAndPublish(String url, Class<T> type, String topic) {
		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(List.of(MediaType.APPLICATION_JSON));
		
		ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<Void>(headers),
				String.class);
		if (response.getBody() == null || response.getBody().isBlank())
			return 0;
		try {
			JsonNode root = objectMapper.readTree(response.getBody());
			if (!root.isArray())
				throw new IllegalStateException("Expected JSON array from NAPIX: " + url);
			int count = 0;
			for (JsonNode node : root) {
				producer.push(topic, objectMapper.treeToValue(node, type));
				count++;
			}
			return count;
		} catch (com.fasterxml.jackson.core.JsonProcessingException e) {
			throw new IllegalStateException("Invalid NAPIX response", e);
		}
	}
	
	@Override
	public List<LgdStateDto> searchStates(LgdRequest request) {

		LgdSearchCriteria criteria = request != null ? request.getCriteria() : null;

		List<LgdStateDto> states = lgdRepository.searchStates(criteria);

		return states;
	}

	// District Search

	@Override
	public List<LgdDistrictDto> searchDistricts(LgdRequest request) {

		LgdSearchCriteria criteria = request != null ? request.getCriteria() : null;

		List<LgdDistrictDto> districts = lgdRepository.searchDistricts(criteria);

		return districts;
	}

	// ULB Search

	@Override
	public List<LgdUlbDto> searchUlbs(LgdRequest request) {

		LgdSearchCriteria criteria = request != null ? request.getCriteria() : null;

		List<LgdUlbDto> ulbs = lgdRepository.searchUlbs(criteria);

		return ulbs;
	}
	
	
	
	
	
}
