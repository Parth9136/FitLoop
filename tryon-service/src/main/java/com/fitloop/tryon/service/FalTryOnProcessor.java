package com.fitloop.tryon.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fitloop.tryon.dto.TryOnDtos.WorkerRenderResponse;
import com.fitloop.tryon.model.TryOnJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
@Primary
@ConditionalOnProperty(name = "fitloop.tryon.processor", havingValue = "fal")
public class FalTryOnProcessor implements TryOnProcessor {

    private static final Logger log = LoggerFactory.getLogger(FalTryOnProcessor.class);
    private final RestClient falClient;
    private final RestClient avatarClient;
    private final String model;
    private final String key;

    public FalTryOnProcessor(
            @Value("${fitloop.fal.key:}") String key,
            @Value("${fitloop.fal.model:fal-ai/fashn/tryon/v1.5}") String model,
            @Value("${fitloop.avatar.base-url:http://localhost:8085}") String avatarBaseUrl) {
        this.key = key;
        this.model = model;
        this.falClient = RestClient.builder().baseUrl("https://queue.fal.run").build();
        this.avatarClient = RestClient.builder().baseUrl(avatarBaseUrl).build();
    }

    @Override
    public WorkerRenderResponse process(TryOnJob job) {
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("FAL_KEY is not configured. Set TRYON_PROCESSOR=mock or provide FAL_KEY in .env.");
        }

        byte[] avatarBytes = avatarClient.get()
                .uri("/api/avatars/{id}/photos/FRONT", job.getAvatarId())
                .header("X-User-Id", String.valueOf(job.getUserId()))
                .retrieve()
                .body(byte[].class);
        if (avatarBytes == null || avatarBytes.length == 0) {
            throw new IllegalStateException("Could not load avatar photo for try-on");
        }

        String humanDataUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(avatarBytes);
        String garmentUrl = job.getGarmentImageUrl();
        if (garmentUrl == null || garmentUrl.isBlank()) {
            throw new IllegalStateException("Garment image URL missing for try-on job");
        }
        Map<String, Object> input = new HashMap<>();
        // Common VTON model fields (provider/model-specific; kept flexible)
        input.put("model_image", humanDataUri);
        input.put("garment_image", garmentUrl);
        input.put("human_image_url", humanDataUri);
        input.put("garment_image_url", garmentUrl);
        input.put("category", mapCategory(job.getProductCategory()));
        input.put("cloth_type", mapCategory(job.getProductCategory()));
        input.put("description", "A " + safe(job.getColourHex()) + " " + safe(job.getProductName()) + ", size " + safe(job.getSize()));

        JsonNode submitted = falClient.post()
                .uri("/" + model)
                .header("Authorization", "Key " + key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(input)
                .retrieve()
                .body(JsonNode.class);

        String imageUrl = extractImageUrl(submitted);
        if (imageUrl == null) {
            String statusUrl = text(submitted, "status_url");
            String responseUrl = text(submitted, "response_url");
            if (statusUrl != null && responseUrl != null) {
                imageUrl = pollForResult(statusUrl, responseUrl);
            }
        }
        if (imageUrl == null || imageUrl.isBlank()) {
            throw new IllegalStateException("Fal try-on did not return an image URL. model=" + model);
        }
        return new WorkerRenderResponse(imageUrl, 0.86);
    }

    private String pollForResult(String statusUrl, String responseUrl) {
        for (int i = 0; i < 45; i++) {
            try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            JsonNode s = falClient.get().uri(statusUrl).header("Authorization", "Key " + key).retrieve().body(JsonNode.class);
            String state = text(s, "status");
            if ("COMPLETED".equalsIgnoreCase(state)) {
                JsonNode r = falClient.get().uri(responseUrl).header("Authorization", "Key " + key).retrieve().body(JsonNode.class);
                String url = extractImageUrl(r);
                if (url != null) return url;
                log.warn("Fal completed but no image URL found in response");
                return null;
            }
            if ("FAILED".equalsIgnoreCase(state) || "CANCELLED".equalsIgnoreCase(state)) {
                throw new IllegalStateException("Fal try-on failed: " + state);
            }
        }
        throw new IllegalStateException("Fal try-on timed out waiting for result");
    }

    private String extractImageUrl(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.has("image") && node.get("image").has("url")) return node.get("image").get("url").asText();
        if (node.has("images") && node.get("images").isArray() && node.get("images").size() > 0) {
            JsonNode first = node.get("images").get(0);
            if (first.has("url")) return first.get("url").asText();
            if (first.isTextual()) return first.asText();
        }
        if (node.has("output")) return extractImageUrl(node.get("output"));
        if (node.has("data")) return extractImageUrl(node.get("data"));
        if (node.has("image_url")) return node.get("image_url").asText();
        return null;
    }

    private String text(JsonNode node, String field) {
        return node != null && node.has(field) && !node.get(field).isNull() ? node.get(field).asText() : null;
    }


    private String mapCategory(String category) {
        if (category == null) return "tops";
        String c = category.toLowerCase();
        if (c.contains("dress") || c.contains("saree") || c.contains("kurta")) return "one-pieces";
        if (c.contains("pant") || c.contains("jean") || c.contains("trouser")) return "bottoms";
        return "tops";
    }
    private String safe(String v) { return v == null ? "" : v.replaceAll("[^a-zA-Z0-9# -]", ""); }
}
