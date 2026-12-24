package org.egov.vendor.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class VendorJournal {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    // The lock covers duplicate checks on both published and proposed identities.
    void lock(String tenant) {
        jdbc.queryForList("select pg_advisory_xact_lock(hashtext('vendor-management'),hashtext(?))",tenant);
    }

    String encode(Object value) {
        try { return mapper.writeValueAsString(value); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize vendor",e); }
    }

    public VendorAdditionalDetails read(String snapshot) {
        if (snapshot == null) return null;
        try { return mapper.readValue(snapshot,VendorAdditionalDetails.class); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Invalid vendor snapshot",e); }
    }

    // Replays across model revisions compare only the fields understood by this service.
    private boolean sameRequest(String stored, String incoming) {
        if (stored.equals(incoming)) return true;
        try {
            var previous = mapper.readTree(stored);
            var next = mapper.readTree(incoming);
            if (!previous.isArray() || previous.size()!=4 || next.size()!=4) return false;
            for (int i=0; i<3; i++) if (!previous.get(i).equals(next.get(i))) return false;
            return mapper.treeToValue(previous.get(3),VendorAdditionalDetails.class)
                    .equals(mapper.treeToValue(next.get(3),VendorAdditionalDetails.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Invalid vendor request snapshot",e);
        }
    }

    VendorAdditionalDetails replay(String tenant, String actor, String key, String body) {
        return jdbc.query("select request_body, snapshot from eg_vendor_revision where tenant_id=? and actor=? and request_key=?",
                rs -> {
                    if (!rs.next()) return null;
                    if (!sameRequest(rs.getString(1),body)) throw conflict("Request ID already used with different data");
                    return read(rs.getString(2));
                },tenant,actor,key);
    }

    static CustomException conflict(String message) {
        return new CustomException("VC09", message);
    }

    void record(VendorAdditionalDetails v, String actor, String key, String action, String remark, String body) {
        jdbc.update("""
                insert into eg_vendor_revision(vendor_id,revision,tenant_id,request_key,actor,action,remark,occurred_at,snapshot,request_body)
                values (?,?,?,?,?,?,?,?,?,?)
                """,v.getVendorAdditionalDetailsId(),v.getRevision(),v.getTenantId(),key,actor,action,remark,
                System.currentTimeMillis(),encode(v),body);
    }

    List<Map<String,Object>> history(String tenant, String id) {
        return jdbc.queryForList("""
                select revision,actor,action,remark,occurred_at,snapshot from eg_vendor_revision
                where tenant_id=? and vendor_id=? order by revision desc
                """,tenant,id);
    }
}