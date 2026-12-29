package org.egov.vendor.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Component
public class VendorMasterConfig {

    @Value("${persister.kafka.topic.save.vendormaster:save-vendor-master}")
    private String saveVendorMasterTopic;

    @Value("${persister.kafka.topic.update.vendormaster:update-vendor-master}")
    private String updateVendorMasterTopic;

    @Value("${egov.mdms.host}")
    private String mdmsHost;

    @Value("${egov.mdms.search.endpoint}")
    private String mdmsEndPoint;

    @Value("${egov.user.host}")
    private String userHost;

    @Value("${egov.user.search.path}")
    private String userSearchPath;

    @Value("${vendor.master.mdms.module:vendor-management}")
    private String mdmsModuleName;

    @Value("${vendor.master.mdms.cache.ttl-seconds:300}")
    private long mdmsCacheTtlSeconds;

    @Value("${vendor.master.mdms.warmup.tenant:${state.level.tenant.id:pg}}")
    private String mdmsWarmupTenant;

    @Value("${vendor.master.idgen.application.name:works.vendor.application.number}")
    private String applicationNoIdgenName;

    @Value("${vendor.master.idgen.code.name:works.vendor.code}")
    private String codeIdgenName;

    @Value("${vendor.workflow.enabled:true}")
    private boolean workflowEnabled;

    @Value("${vendor.workflow.host:${egov.workflow.host:${workflow.context.path:http://localhost:8280/}}}")
    private String workflowHost;

    @Value("${vendor.workflow.transition.path:egov-workflow-v2/egov-wf/process/_transition}")
    private String workflowTransitionPath;

    @Value("${vendor.workflow.business-service:vendor-management}")
    private String workflowBusinessService;

    @Value("${vendor.workflow.module-name:vendor-management}")
    private String workflowModuleName;

    @Value("${egov.finance.host:http://egov-finance.egov:8080/}")
    private String financeHost;

    @Value("${vendor.finance.contractor.create.path:/services/EGF/contractor/create}")
    private String financeContractorCreatePath;

    @Value("${vendor.finance.contractor.update.path:/services/EGF/contractor/update}")
    private String financeContractorUpdatePath;

    @Value("${vendor.finance.contractor.search.path:/services/EGF/contractor/ajaxsearch/view}")
    private String financeContractorSearchPath;

    @Value("${vendor.finance.supplier.create.path:/services/EGF/supplier/create}")
    private String financeSupplierCreatePath;

    @Value("${vendor.finance.supplier.update.path:/services/EGF/supplier/update}")
    private String financeSupplierUpdatePath;

    @Value("${vendor.finance.supplier.search.path:/services/EGF/supplier/ajaxsearch/view}")
    private String financeSupplierSearchPath;
}
