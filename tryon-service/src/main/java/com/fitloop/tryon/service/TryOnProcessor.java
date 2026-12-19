package com.fitloop.tryon.service;

import com.fitloop.tryon.dto.TryOnDtos.WorkerRenderResponse;
import com.fitloop.tryon.model.TryOnJob;

public interface TryOnProcessor {
    WorkerRenderResponse process(TryOnJob job);
}
