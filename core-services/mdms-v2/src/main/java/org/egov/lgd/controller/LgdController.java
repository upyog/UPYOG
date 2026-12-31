package org.egov.lgd.controller;

import java.util.List;
import java.util.Map;

import org.egov.lgd.model.LgdDistrictDto;
import org.egov.lgd.model.LgdRequest;
import org.egov.lgd.model.LgdStateDto;
import org.egov.lgd.model.LgdUlbDto;
import org.egov.lgd.service.LgdSyncService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/lgd/v1")
@RequiredArgsConstructor
public class LgdController {

	private final LgdSyncService service;

	@PostMapping("/sync/states")
	public ResponseEntity<Map<String, Object>> states() {

		int count = service.syncStates();

		return new ResponseEntity<>(Map.of("entityType", "STATE", "recordsSubmitted", count, "status", "SUBMITTED"),
				HttpStatus.ACCEPTED);
	}

	@PostMapping(value = "/sync/districts")
	public ResponseEntity<Map<String, Object>> districts() {

		int count = service.syncDistricts();

		return new ResponseEntity<>(Map.of("entityType", "DISTRICT", "recordsSubmitted", count, "status", "SUBMITTED"),
				HttpStatus.ACCEPTED);
	}

	@PostMapping(value = "/sync/ulbs")
	public ResponseEntity<Map<String, Object>> ulbs() {

		int count = service.syncAllUlbs();

		return new ResponseEntity<>(Map.of("entityType", "ULB", "recordsSubmitted", count, "status", "SUBMITTED"),
				HttpStatus.ACCEPTED);
	}

	@PostMapping("/search/states")
	public ResponseEntity<List<LgdStateDto>> getStates(@RequestBody(required = false) LgdRequest criteria) {

		return ResponseEntity.ok(service.searchStates(criteria));
	}

	@PostMapping("/search/districts")
	public ResponseEntity<List<LgdDistrictDto>> getDistricts(@RequestBody(required = false) LgdRequest criteria) {

		return ResponseEntity.ok(service.searchDistricts(criteria));
	}

	@PostMapping("/search/ulbs")
	public ResponseEntity<List<LgdUlbDto>> getULBS(@RequestBody(required = false) LgdRequest criteria) {

		return ResponseEntity.ok(service.searchUlbs(criteria));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, String>> invalid(IllegalArgumentException e) {

		return new ResponseEntity<>(Map.of("error", e.getMessage()), HttpStatus.BAD_REQUEST);
	}

}