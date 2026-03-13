package com.afsinb.worker;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.*;

@Slf4j
@Service
public class WorkerService {

    // INTENTIONAL BUG #1: Memory leak - never cleared
    private List<String> memoryLeak = new ArrayList<>();

    // Dynamic anomaly toggles for live demos
    private volatile int leakMultiplier = 1;
    private volatile long extraDelayMs = 0;
    private volatile boolean failureModeEnabled = false;

    private long jobsProcessed = 0;
    private long jobsFailed = 0;
    private long processingTime = 0;

    @Scheduled(fixedRate = 5000)
    public void processJobs() {
        try {
            long startTime = System.currentTimeMillis();

            log.info("Processing batch of jobs...");

            for (int i = 0; i < 10; i++) {
                for (int j = 0; j < Math.max(1, leakMultiplier); j++) {
                    memoryLeak.add("Job_" + UUID.randomUUID().toString());
                }

                if (i % 3 == 0) {
                    Thread.sleep(100 + extraDelayMs);
                }

                if (failureModeEnabled && i % 4 == 0) {
                    jobsFailed++;
                    log.error("Injected worker failure while processing job batch (i={})", i);
                }

                jobsProcessed++;
            }

            processingTime = System.currentTimeMillis() - startTime;
            log.info("Batch processing completed. Time: {}ms, Memory leak size: {}, leakMultiplier={}, extraDelayMs={}, failureMode={}",
                    processingTime, memoryLeak.size(), leakMultiplier, extraDelayMs, failureModeEnabled);

        } catch (Exception e) {
            jobsFailed++;
            log.error("Job processing failed", e);
        }
    }

    public long getJobsProcessed() {
        return jobsProcessed;
    }

    public long getJobsFailed() {
        return jobsFailed;
    }

    public long getMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
    }

    public long getProcessingTime() {
        return processingTime;
    }

    public long getLeakSize() {
        return memoryLeak.size();
    }

    public void setLeakMultiplier(int leakMultiplier) {
        this.leakMultiplier = Math.max(1, leakMultiplier);
        log.warn("Anomaly toggle changed: leakMultiplier={}", this.leakMultiplier);
    }

    public void setExtraDelayMs(long extraDelayMs) {
        this.extraDelayMs = Math.max(0, extraDelayMs);
        log.warn("Anomaly toggle changed: extraDelayMs={}", this.extraDelayMs);
    }

    public void setFailureModeEnabled(boolean failureModeEnabled) {
        this.failureModeEnabled = failureModeEnabled;
        log.warn("Anomaly toggle changed: failureModeEnabled={}", this.failureModeEnabled);
    }

    public void clearLeak() {
        memoryLeak.clear();
        log.info("Worker memory leak buffer cleared");
    }

    public Map<String, Object> anomalyState() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("leak_multiplier", leakMultiplier);
        state.put("extra_delay_ms", extraDelayMs);
        state.put("failure_mode_enabled", failureModeEnabled);
        state.put("leak_size", memoryLeak.size());
        state.put("jobs_failed", jobsFailed);
        return state;
    }
}
