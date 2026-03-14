package com.afsinb.worker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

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
            "errors", workerService.getJobsFailed(),
            "jobs_processed", workerService.getJobsProcessed(),
            "jobs_failed", workerService.getJobsFailed(),
            "memory_mb", workerService.getMemoryUsage(),
            "cache_size", 0,
            "leak_size", workerService.getLeakSize(),
            "processing_time_ms", workerService.getProcessingTime()
        );
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of(
            "processed", workerService.getJobsProcessed(),
            "failed", workerService.getJobsFailed(),
            "memory", workerService.getMemoryUsage(),
            "leak_size", workerService.getLeakSize(),
            "timestamp", System.currentTimeMillis()
        );
    }

    @GetMapping("/admin/anomalies")
    public Map<String, Object> anomalyState() {
        return workerService.anomalyState();
    }

    @PostMapping("/admin/anomalies")
    public Map<String, Object> configureAnomalies(
            @RequestParam(required = false) Integer leakMultiplier,
            @RequestParam(required = false) Long extraDelayMs,
            @RequestParam(required = false) Boolean failureModeEnabled,
            @RequestParam(required = false) Integer poisonBatchFailures,
            @RequestParam(required = false) Boolean autoChaosEnabled,
            @RequestParam(required = false, defaultValue = "false") boolean clearLeak
    ) {
        if (leakMultiplier != null) {
            workerService.setLeakMultiplier(leakMultiplier);
        }
        if (extraDelayMs != null) {
            workerService.setExtraDelayMs(extraDelayMs);
        }
        if (failureModeEnabled != null) {
            workerService.setFailureModeEnabled(failureModeEnabled);
        }
        if (poisonBatchFailures != null) {
            workerService.injectPoisonBatchFailures(poisonBatchFailures);
        }
        if (autoChaosEnabled != null) {
            workerService.setAutoChaosEnabled(autoChaosEnabled);
        }
        if (clearLeak) {
            workerService.clearLeak();
        }
        return workerService.anomalyState();
    }
}
