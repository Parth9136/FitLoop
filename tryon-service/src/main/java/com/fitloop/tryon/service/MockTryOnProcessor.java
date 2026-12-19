package com.fitloop.tryon.service;

import com.fitloop.tryon.dto.TryOnDtos.WorkerRenderResponse;
import com.fitloop.tryon.model.TryOnJob;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fitloop.tryon.processor", havingValue = "mock", matchIfMissing = true)
public class MockTryOnProcessor implements TryOnProcessor {

    @Override
    public WorkerRenderResponse process(TryOnJob job) {
        return new WorkerRenderResponse(
                "/api/tryon/previews/" + job.getId() + ".svg",
                0.78
        );
    }
}
