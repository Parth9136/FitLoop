package com.fitloop.returnguard.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Slf4j
@Component
public class TryOnClient {

    private final RestClient restClient;

    public TryOnClient(@Value("${fitloop.tryon.base-url:http://localhost:8086}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }

    public SessionSummary summary(Long sessionId) {
        if (sessionId == null) {
            return null;
        }
        try {
            return restClient.get()
                    .uri("/api/tryon/sessions/{id}/summary", sessionId)
                    .retrieve()
                    .body(SessionSummary.class);
        } catch (Exception ex) {
            log.warn("Could not load try-on session {}: {}", sessionId, ex.getMessage());
            return null;
        }
    }

    public record SessionSummary(
            Long sessionId,
            Long productVariantId,
            List<String> sizesTried,
            List<String> scenesTried,
            String recommendedSize,
            String selectedSize,
            int previewsGenerated
    ) {
    }
}
