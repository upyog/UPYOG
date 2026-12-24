package org.egov.vendor.kafka;

import lombok.RequiredArgsConstructor;
import org.egov.vendor.config.VendorConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/** Only committed revisions are visible here. The persister deduplicates redeliveries. */
@Service
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name="vendor.audit.publish",matchIfMissing=true)
public class Producer {
    private final JdbcTemplate jdbc;
    private final VendorConfiguration config;
    private final KafkaTemplate<String,Object> kafka;

    @Scheduled(initialDelay = 3000, fixedDelayString = "${vendor.audit.delay:3000}")
    @Transactional(rollbackFor = Exception.class)
    public void publish() throws Exception {
        for (var event : jdbc.queryForList("""
                select vendor_id, revision, tenant_id, actor, action, occurred_at from eg_vendor_revision
                where not sent order by occurred_at limit 25 for update skip locked
                """)) {
            String topic = ((Number)event.get("revision")).longValue() == 1
                    ? config.getSaveVendorAdditionalDetails() : config.getUpdateVendorAdditionalDetails();
            kafka.send(topic,event.get("vendor_id").toString(),event).get(15,TimeUnit.SECONDS);
            jdbc.update("update eg_vendor_revision set sent=true where vendor_id=? and revision=?",
                    event.get("vendor_id"),event.get("revision"));
        }
    }
}