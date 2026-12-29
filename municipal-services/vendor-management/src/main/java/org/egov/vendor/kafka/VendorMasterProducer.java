package org.egov.vendor.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.tracer.model.CustomException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Publishes Vendor Master events directly to Kafka for egov-persister. */
@Slf4j
@Service
@RequiredArgsConstructor
public class VendorMasterProducer {

    private final KafkaTemplate<String, Object> kafka;

    public void push(String topic, Object value) {
        push(topic, null, value);
    }

    public void push(String topic, String key, Object value) {
        try {
            if (key == null) {
                kafka.send(topic, value).get(15, TimeUnit.SECONDS);
            } else {
                kafka.send(topic, key, value).get(15, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while publishing to Kafka topic {}", topic, e);
            throw new CustomException("KAFKA_PUBLISH_ERROR", "Interrupted while publishing vendor master event to Kafka");
        } catch (ExecutionException | TimeoutException e) {
            log.error("Failed to publish to Kafka topic {} with key {}", topic, key, e);
            throw new CustomException("KAFKA_PUBLISH_ERROR",
                    "Failed to publish vendor master event to Kafka: " + e.getMessage());
        }
    }
}
