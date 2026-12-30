package org.egov.vendor.config;

import com.fasterxml.jackson.databind.DeserializationFeature;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.config.TracerConfiguration;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.annotation.PostConstruct;
import java.util.TimeZone;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Component
@Import({TracerConfiguration.class})
public class VendorConfiguration {

    @Value("${app.timezone}")
    private String timeZone;

    // Persister Config
    @Value("${persister.kafka.topic.save.vendordetails}")
    private String saveVendorAdditionalDetails;

    @Value("${persister.kafka.topic.update.vendordetails}")
    private String updateVendorAdditionalDetails;

    // MDMS
    @Value("${egov.mdms.host}")
    private String mdmsHost;

    @Value("${egov.mdms.search.endpoint}")
    private String mdmsEndPoint;

    // User Configuration
    @Value("${egov.user.host}")
    private String userHost;

    @Value("${egov.user.context.path}")
    private String userContextPath;

    @Value("${egov.user.create.path}")
    private String userCreateEndpoint;

    @Value("${egov.user.search.path}")
    private String userSearchEndpoint;

    @Value("${egov.user.update.path}")
    private String userUpdateEndpoint;

    @Value("${egov.user.username.prefix}")
    private String usernamePrefix;


    // Idgen Config
    @Value("${egov.idgen.host}")
    private String idGenHost;

    @Value("${egov.idgen.path}")
    private String idGenPath;

    @Value("${egov.idgen.vendor.registration.name}")
    private String applicationNoIdgenName;

    @Value("${egov.idgen.vendor.registration.format}")
    private String applicationNoIdgenFormat;

    @Value("${kafka.config.bootstrap_server_config}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    @Value("${spring.kafka.consumer.key-deserializer}")
    private String keyDeserializerClass;

    @Value("${spring.kafka.consumer.value-deserializer}")
    private String valueDeserializerClass;

    // Vendor Master Config
    @Value("${persister.kafka.topic.save.vendormaster:save-vendor-master}")
    private String saveVendorMasterTopic;

    @Value("${persister.kafka.topic.update.vendormaster:update-vendor-master}")
    private String updateVendorMasterTopic;

    @Value("${vendor.master.mdms.module:vendor-management}")
    private String mdmsModuleName;

    @Value("${vendor.master.mdms.cache.ttl-seconds:300}")
    private long mdmsCacheTtlSeconds;

    @Value("${vendor.master.mdms.warmup.tenant:${state.level.tenant.id:pg}}")
    private String mdmsWarmupTenant;

    @Value("${vendor.master.idgen.application.name:works.vendor.application.number}")
    private String vendorMasterApplicationNoIdgenName;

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


    @PostConstruct
    public void initialize() {
        TimeZone.setDefault(TimeZone.getTimeZone(timeZone));
    }


    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        objectMapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        objectMapper.setTimeZone(TimeZone.getTimeZone(timeZone));
        return objectMapper;
    }

    @Bean
    public MappingJackson2HttpMessageConverter jacksonConverter(ObjectMapper objectMapper) {
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setObjectMapper(objectMapper);
        return converter;
    }

    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }


}
