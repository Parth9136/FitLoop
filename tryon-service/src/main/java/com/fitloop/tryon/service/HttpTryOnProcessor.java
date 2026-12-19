package com.fitloop.tryon.service;

import com.fitloop.tryon.dto.TryOnDtos.WorkerRenderRequest;
import com.fitloop.tryon.dto.TryOnDtos.WorkerRenderResponse;
import com.fitloop.tryon.model.TryOnJob;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "fitloop.tryon.processor", havingValue = "worker")
public class HttpTryOnProcessor implements TryOnProcessor {

    private final RestClient restClient;

    public HttpTryOnProcessor(@Value("${fitloop.worker.base-url}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }

    @Override
    public WorkerRenderResponse process(TryOnJob job) {
        WorkerRenderRequest request = new WorkerRenderRequest(
                job.getId(),
                job.getAvatarId(),
                "/api/avatars/" + job.getAvatarId() + "/photos/FRONT",
                job.getColourHex(),
                job.getSize(),
                job.getSceneId()
        );

        WorkerRenderResponse response = restClient.post()
                .uri("/render")
                .body(request)
                .retrieve()
                .body(WorkerRenderResponse.class);

        if (response == null || response.previewUrl() == null) {
            throw new IllegalStateException("Try-on worker returned an empty response");
        }
        return response;
    }
}
