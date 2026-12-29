package org.egov.vendor.service.v2;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.web.models.v2.VendorMaster;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class VendorMasterJournal {

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public void lock(String tenant) {
        jdbc.queryForList("select pg_advisory_xact_lock(hashtext('vendor-master-v2'),hashtext(?))", tenant);
    }

    public String encode(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize vendor master", e);
        }
    }

    public VendorMaster read(String snapshot) {
        if (snapshot == null) {
            return null;
        }
        try {
            return mapper.readValue(snapshot, VendorMaster.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Invalid vendor master snapshot", e);
        }
    }

    private boolean sameRequest(String stored, String incoming) {
        if (stored.equals(incoming)) {
            return true;
        }
        try {
            var previous = mapper.readTree(stored);
            var next = mapper.readTree(incoming);
            if (!previous.isArray() || previous.size() != 4 || next.size() != 4) {
                return false;
            }
            for (int i = 0; i < 3; i++) {
                if (!previous.get(i).equals(next.get(i))) {
                    return false;
                }
            }
            return mapper.treeToValue(previous.get(3), VendorMaster.class)
                    .equals(mapper.treeToValue(next.get(3), VendorMaster.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Invalid vendor master request snapshot", e);
        }
    }

    public VendorMaster replay(String tenant, String actor, String key, String body) {
        return jdbc.query(
                "select request_body, snapshot from ug_vendor_master_revision "
                        + "where tenant_id=? and actor=? and request_key=?",
                rs -> {
                    if (!rs.next()) {
                        return null;
                    }
                    if (!sameRequest(rs.getString(1), body)) {
                        throw conflict("Request ID already used with different data");
                    }
                    return read(rs.getString(2));
                }, tenant, actor, key);
    }

    public static CustomException conflict(String message) {
        return new CustomException("VC09", message);
    }

    public List<Map<String, Object>> history(String tenant, String id) {
        return jdbc.queryForList(
                "select revision,actor,action,remark,occurred_at,snapshot from ug_vendor_master_revision "
                        + "where tenant_id=? and vendor_master_id=? order by revision desc",
                tenant, id);
    }
}
