package com.fitloop.returnguard.config;

import com.fitloop.returnguard.model.OutboxEvent;
import com.fitloop.returnguard.repository.ReturnOutboxRepository;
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
public class ReturnOutboxRelay {

    private final ReturnOutboxRepository repository;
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
        if (!enabled) return;

        for (OutboxEvent event : repository.findByPublishedAtIsNullOrderByCreatedAtAsc(
                PageRequest.of(0, batchSize))) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getAggregateId(), event.getPayload())
                        .get(timeoutSeconds, TimeUnit.SECONDS);
                event.setPublishedAt(LocalDateTime.now());
                event.setLastError(null);
            } catch (Exception ex) {
                event.setAttempts(event.getAttempts() + 1);
                String message = ex.getMessage() == null ? "unknown error" : ex.getMessage();
                event.setLastError(message.length() > 480 ? message.substring(0, 480) : message);
                log.warn("Return outbox event {} not published: {}", event.getId(), event.getLastError());
            }
            repository.save(event);
        }
    }
}
