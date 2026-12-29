package org.egov.vendor.service.v2;

import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.config.VendorMasterConfig;
import org.egov.vendor.repository.IdGenRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VendorMasterIdGenService {

    private final VendorMasterConfig config;
    private final IdGenRepository ids;

    public String applicationNumber(RequestInfo info, String tenant) {
        return generate(info, tenant, config.getApplicationNoIdgenName());
    }

    public String generate(RequestInfo info, String tenant, String name) {
        var result = ids.getIds(info, tenant, name, 1);
        if (result == null || result.getIdResponses() == null || result.getIdResponses().size() != 1
                || result.getIdResponses().get(0) == null
                || VendorMasterRules.blank(result.getIdResponses().get(0).getId())) {
            throw new CustomException("VC11",
                    "IDGen returned no usable ID for " + name + ". Check the MDMS format and database sequence.");
        }
        return result.getIdResponses().get(0).getId();
    }
}
