
package org.egov.lgd.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import org.egov.lgd.model.LgdDistrictDto;
import org.egov.lgd.model.LgdSearchCriteria;
import org.egov.lgd.model.LgdStateDto;
import org.egov.lgd.model.LgdUlbDto;
import org.egov.lgd.model.QueryData;
import org.egov.lgd.querybuilder.LgdDataQueryBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class LgdRepository {

    private final JdbcTemplate jdbc;
    private final LgdDataQueryBuilder queryBuilder;

    public List<LgdStateDto> searchStates(LgdSearchCriteria criteria) {

        QueryData query = queryBuilder.getStateQuery(criteria);

        return jdbc.query(
                query.getQuery(),
                (rs, rowNum) -> mapState(rs),
                query.getParams()
        );
    }

    public List<LgdDistrictDto> searchDistricts(LgdSearchCriteria criteria) {

        QueryData query = queryBuilder.getDistrictQuery(criteria);

        return jdbc.query(
                query.getQuery(),
                (rs, rowNum) -> mapDistrict(rs),
                query.getParams()
        );
    }

    public List<LgdUlbDto> searchUlbs(LgdSearchCriteria criteria) {

        QueryData query = queryBuilder.getUlbQuery(criteria);

        return jdbc.query(
                query.getQuery(),
                (rs, rowNum) -> mapUlb(rs),
                query.getParams()
        );
    }

    private LgdStateDto mapState(ResultSet rs) throws SQLException {
        return new LgdStateDto(
                rs.getObject("stateCode", Integer.class),
                rs.getString("stateNameEnglish"),
                rs.getString("stateNameLocal"),
                rs.getString("shortName"),
                rs.getString("census2011Code"),
                rs.getString("census2001Code"),
                rs.getString("effectiveDate"),
                rs.getString("lastUpdated"),
                rs.getObject("majorVersion", Integer.class),
                rs.getObject("minorVersion", Integer.class),
                rs.getString("stateorUt"),
                rs.getObject("transactionId", Long.class),
                rs.getObject("operationCode", Integer.class),
                rs.getString("transactionDescription"),
                rs.getObject("isActive", Boolean.class));
    }

    
    private LgdDistrictDto mapDistrict(ResultSet rs) throws SQLException {
        return new LgdDistrictDto(
                rs.getObject("districtCode", Integer.class),
                rs.getString("districtNameEnglish"),
                rs.getString("districtNameLocal"),
                rs.getObject("stateCode", Integer.class),
                rs.getString("census2011Code"),
                rs.getString("census2001Code"),
                rs.getString("effectiveDate"),
                rs.getString("lastUpdated"),
                rs.getObject("majorVersion", Integer.class),
                rs.getObject("minorVersion", Integer.class),
                rs.getObject("transactionId", Long.class),
                rs.getObject("operationCode", Integer.class),
                rs.getString("transactionDescription"),
                rs.getObject("isActive", Boolean.class));
    }


    private LgdUlbDto mapUlb(ResultSet rs) throws SQLException {
        return new LgdUlbDto(
                rs.getObject("localBodyCode", Integer.class),
                rs.getString("localBodyNameEnglish"),
                rs.getString("localBodyNameLocal"),
                rs.getObject("localBodyTypeCode", Integer.class),
                rs.getString("localBodyTypeName"),
                rs.getObject("stateCode", Integer.class),
                rs.getString("census2011Code"),
                rs.getString("census2001Code"),
                rs.getString("effectiveDate"),
                rs.getString("lastUpdated"),
                rs.getObject("majorVersion", Integer.class),
                rs.getObject("minorVersion", Integer.class),
                rs.getObject("transactionId", Long.class),
                rs.getObject("operationCode", Integer.class),
                rs.getString("transactionDescription"),
                rs.getObject("isActive", Boolean.class),
                rs.getString("coverage"),
                rs.getObject("parentLocalBodyCode", Integer.class));
    }
}
