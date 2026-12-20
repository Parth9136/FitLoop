package com.fitloop.tryon.service;

import com.fitloop.tryon.dto.TryOnDtos.WorkerRenderResponse;
import com.fitloop.tryon.model.TryOnJob;
import org.springframework.stereotype.Component;

@Component
public class MockTryOnProcessor implements TryOnProcessor {

    @Override
    public WorkerRenderResponse process(TryOnJob job) {
        return new WorkerRenderResponse(
                "/api/tryon/previews/" + job.getId() + ".svg",
                0.78
        );
    }
}
