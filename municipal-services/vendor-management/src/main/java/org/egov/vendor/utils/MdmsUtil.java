package org.egov.vendor.utils;

import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.mdms.model.MasterDetail;
import org.egov.mdms.model.MdmsCriteria;
import org.egov.mdms.model.MdmsCriteriaReq;
import org.egov.mdms.model.ModuleDetail;
import org.egov.vendor.config.VendorConfiguration;
import org.egov.vendor.repository.ServiceRequestRepository;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MdmsUtil {


    private final VendorConfiguration config;
    private final ServiceRequestRepository client;

    public Object mDMSCall(RequestInfo info, String tenantId) {
        String host = config.getMdmsHost().replaceAll("/+$","");
        String path = config.getMdmsEndPoint().replaceFirst("^/+","");
        return client.fetchResult(new StringBuilder(host+"/"+path),getMDMSRequest(info,tenantId));
    }

    public MdmsCriteriaReq getMDMSRequest(RequestInfo info, String tenantId) {
        var masters = new ArrayList<MasterDetail>();
        for (String name : List.of(VendorConstants.VENDOR_CLASSIFICATION,VendorConstants.VENDOR_ENTITY_TYPE,
                VendorConstants.VENDOR_STATUS,VendorConstants.VENDOR_INTEGRATION_MODE)) {
            masters.add(MasterDetail.builder().name(name).filter("$[?(@.active==true)].code").build());
        }
        masters.add(MasterDetail.builder().name("VendorPolicy").build());
        var module = ModuleDetail.builder().masterDetails(masters)
                .moduleName(VendorConstants.VENDOR_MANAGEMENT_MODULE).build();
        var criteria = MdmsCriteria.builder().moduleDetails(List.of(module)).tenantId(tenantId).build();
        return MdmsCriteriaReq.builder().mdmsCriteria(criteria).requestInfo(info).build();
    }
}