package org.egov.lgd.service;

import java.util.List;

import org.egov.lgd.model.LgdDistrictDto;
import org.egov.lgd.model.LgdRequest;
import org.egov.lgd.model.LgdSearchCriteria;
import org.egov.lgd.model.LgdStateDto;
import org.egov.lgd.model.LgdUlbDto;

public interface LgdSyncService {
	int syncStates();

	int syncDistricts();

	int syncUlbs(int stateCode, int page);

	int syncAllUlbs();

	int syncAllUlbsForState(int stateCode);
	

	List<LgdUlbDto> searchUlbs(LgdRequest request);

	List<LgdDistrictDto> searchDistricts(LgdRequest request);


	List<LgdStateDto> searchStates(LgdRequest request);
}
