package com.fitloop.tryon.config;

import com.fitloop.tryon.model.OutboxEvent;
import com.fitloop.tryon.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaOutboxRelay {

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${fitloop.kafka.enabled:false}")
    private boolean enabled;

    @Value("${fitloop.kafka.batch-size:50}")
    private int batchSize;

    @Value("${fitloop.kafka.send-timeout-seconds:5}")
    private long timeoutSeconds;

    @Scheduled(fixedDelayString = "${fitloop.kafka.outbox-poll-ms:2000}")
    @Transactional
    public void publishPending() {
        if (!enabled) {
            return;
        }

        for (OutboxEvent event : repository.findByPublishedAtIsNullOrderByCreatedAtAsc(
                PageRequest.of(0, batchSize))) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getAggregateId(), event.getPayload())
                        .get(timeoutSeconds, TimeUnit.SECONDS);
                event.setPublishedAt(LocalDateTime.now());
                event.setLastError(null);
            } catch (Exception ex) {
                event.setAttempts(event.getAttempts() + 1);
                event.setLastError(trim(ex.getMessage()));
                log.warn("Kafka outbox event {} not published: {}", event.getId(), event.getLastError());
            }
            repository.save(event);
        }
    }

    private String trim(String value) {
        if (value == null) return "unknown error";
        return value.length() > 480 ? value.substring(0, 480) : value;
    }
}
