
package org.egov.lgd.querybuilder;

import java.util.ArrayList;
import java.util.List;

import org.egov.lgd.model.LgdSearchCriteria;
import org.egov.lgd.model.QueryData;
import org.springframework.stereotype.Component;

@Component
public class LgdDataQueryBuilder {

	private static final String STATE_QUERY = "SELECT state_code AS \"stateCode\", state_name_english AS \"stateNameEnglish\", state_name_local AS \"stateNameLocal\", short_name AS \"shortName\", census2011_code AS \"census2011Code\", census2001_code AS \"census2001Code\", effective_date::text AS \"effectiveDate\", last_updated::text AS \"lastUpdated\", major_version AS \"majorVersion\", minor_version AS \"minorVersion\", state_or_ut AS \"stateorUt\", transaction_id AS \"transactionId\", operation_code AS \"operationCode\", transaction_description AS \"transactionDescription\", is_active AS \"isActive\" FROM ug_lgd_state ";

	private static final String DISTRICT_QUERY = "SELECT district_code AS \"districtCode\", district_name_english AS \"districtNameEnglish\", district_name_local AS \"districtNameLocal\", state_code AS \"stateCode\", census2011_code AS \"census2011Code\",census2001_code AS \"census2001Code\", effective_date::text AS \"effectiveDate\", last_updated::text AS \"lastUpdated\", major_version AS \"majorVersion\", minor_version AS \"minorVersion\", transaction_id AS \"transactionId\", operation_code AS \"operationCode\", transaction_description AS \"transactionDescription\", is_active AS \"isActive\" FROM ug_lgd_district ";

	private static final String ULB_QUERY = "SELECT local_body_code AS \"localBodyCode\", local_body_name_english AS \"localBodyNameEnglish\", local_body_name_local AS \"localBodyNameLocal\", local_body_type_code AS \"localBodyTypeCode\", local_body_type_name AS \"localBodyTypeName\", state_code AS \"stateCode\", census2011_code AS \"census2011Code\", census2001_code AS \"census2001Code\", effective_date::text AS \"effectiveDate\", last_updated::text AS \"lastUpdated\", major_version AS \"majorVersion\", minor_version AS \"minorVersion\", transaction_id AS \"transactionId\", operation_code AS \"operationCode\", transaction_description AS \"transactionDescription\", is_active AS \"isActive\", coverage AS \"coverage\", parent_local_body_code AS \"parentLocalBodyCode\" FROM ug_lgd_ulb ";

	public QueryData getStateQuery(LgdSearchCriteria criteria) {
		return buildQuery(STATE_QUERY, criteria,"census2011_code", "state_code");
	}

	public QueryData getDistrictQuery(LgdSearchCriteria criteria) {
		return buildQuery(DISTRICT_QUERY, criteria,"census2011_code", "district_code");
	}

	public QueryData getUlbQuery(LgdSearchCriteria criteria) {
		return buildQuery(ULB_QUERY, criteria,"census2011_code", "local_body_code");
	}

	private QueryData buildQuery(String baseQuery, LgdSearchCriteria criteria, String codeColumn,String sortColumn) {

		StringBuilder query = new StringBuilder(baseQuery);
		List<Object> params = new ArrayList<>();

		if (criteria != null) {

			List<String> conditions = new ArrayList<>();

			if (criteria.getCode() != null) {
				conditions.add(codeColumn + " = ?");
				params.add(criteria.getCode());
			}

			if (criteria.getStateCode() != null) {
				conditions.add("state_code = ?");
				params.add(criteria.getStateCode());
			}

			if (criteria.getLocalBodyTypeCode() != null) {
				conditions.add("local_body_type_code = ?");
				params.add(criteria.getLocalBodyTypeCode());
			}

			if (criteria.getIsActive() != null) {
				conditions.add("is_active = ?");
				params.add(criteria.getIsActive());
			}

			if (!conditions.isEmpty()) {
				query.append(" WHERE ").append(String.join(" AND ", conditions));
			}
		}

		query.append(" ORDER BY ").append(sortColumn);

		return new QueryData(query.toString(), params.toArray());
	}

	
}
