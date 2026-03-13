package com.afsinb.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/worker")
@RequiredArgsConstructor
public class HealthController {

    private final WorkerService workerService;

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "service", "worker-service",
            "jobs_processed", workerService.getJobsProcessed(),
            "jobs_failed", workerService.getJobsFailed(),
            "memory_mb", workerService.getMemoryUsage(),
            "processing_time_ms", workerService.getProcessingTime()
        );
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of(
            "processed", workerService.getJobsProcessed(),
            "failed", workerService.getJobsFailed(),
            "memory", workerService.getMemoryUsage(),
            "timestamp", System.currentTimeMillis()
        );
    }
}
