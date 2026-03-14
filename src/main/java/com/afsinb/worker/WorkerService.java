package com.afsinb.worker;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
public class WorkerService {

    private final List<String> memoryLeak = new ArrayList<>();
    private final Map<String, String> inFlight = new HashMap<>();

    private volatile int leakMultiplier = 1;
    private volatile long extraDelayMs = 0;
    private volatile boolean failureModeEnabled = false;
    private volatile int poisonBatchFailuresRemaining = 0;
    private volatile boolean autoChaosEnabled = true;

    private final Random random = new Random();

    private long jobsProcessed = 0;
    private long jobsFailed = 0;
    private long processingTime = 0;

    @Scheduled(fixedRate = 5000)
    public void processJobs() {
        try {
            long startTime = System.currentTimeMillis();
            int effectiveLeakMultiplier = Math.max(1, leakMultiplier);

            if (autoChaosEnabled && random.nextInt(100) < 35) {
                effectiveLeakMultiplier = Math.max(effectiveLeakMultiplier, 40);
                log.warn("Natural anomaly: leak spike enabled for this batch");
            }

            if (autoChaosEnabled && random.nextInt(100) < 12) {
                poisonBatchFailuresRemaining = Math.max(poisonBatchFailuresRemaining, 1);
            }

            if (poisonBatchFailuresRemaining > 0) {
                poisonBatchFailuresRemaining--;
                log.error("Unknown anomaly triggered: WorkerPoisonBatchException. Remaining={}",
                        poisonBatchFailuresRemaining);
                throw new WorkerPoisonBatchException("Poison batch payload detected in worker queue");
            }

            for (int i = 0; i < 10; i++) {
                for (int j = 0; j < effectiveLeakMultiplier; j++) {
                    memoryLeak.add("Job_" + UUID.randomUUID());
                }

                inFlight.put("job-" + i, "RUNNING");

                if (i % 3 == 0) {
                    Thread.sleep(100 + extraDelayMs);
                }

                if (failureModeEnabled && i % 4 == 0) {
                    jobsFailed++;
                    log.error("Injected worker failure while processing batch item={}", i);
                }

                if (autoChaosEnabled && i == 5 && random.nextInt(100) < 15) {
                    Map<String, String> broken = null;
                    broken.get("npe");
                }

                jobsProcessed++;
            }

            if (autoChaosEnabled && random.nextInt(100) < 18) {
                runRaceProbe();
            }

            processingTime = System.currentTimeMillis() - startTime;
            log.info("Batch completed. Time={}ms, leakSize={}, jobsFailed={}",
                    processingTime, memoryLeak.size(), jobsFailed);

        } catch (Exception e) {
            jobsFailed++;
            log.error("Job processing failed", e);
        }
    }

    private void runRaceProbe() {
        try {
            for (String key : inFlight.keySet()) {
                if (key.endsWith("1")) {
                    inFlight.remove(key);
                }
            }
        } catch (ConcurrentModificationException e) {
            jobsFailed++;
            log.error("Race condition anomaly detected in worker inFlight map", e);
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

    public void setAutoChaosEnabled(boolean enabled) {
        this.autoChaosEnabled = enabled;
        log.warn("Anomaly toggle changed: autoChaosEnabled={}", this.autoChaosEnabled);
    }

    public void injectPoisonBatchFailures(int count) {
        this.poisonBatchFailuresRemaining = Math.max(0, count);
        log.warn("Unknown anomaly failures scheduled: {}", this.poisonBatchFailuresRemaining);
    }

    public void clearLeak() {
        memoryLeak.clear();
        inFlight.clear();
        log.info("Worker memory buffers cleared");
    }

    public Map<String, Object> anomalyState() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("leak_multiplier", leakMultiplier);
        state.put("extra_delay_ms", extraDelayMs);
        state.put("failure_mode_enabled", failureModeEnabled);
        state.put("poison_batch_failures_remaining", poisonBatchFailuresRemaining);
        state.put("auto_chaos_enabled", autoChaosEnabled);
        state.put("leak_size", memoryLeak.size());
        state.put("jobs_failed", jobsFailed);
        return state;
    }

    static class WorkerPoisonBatchException extends RuntimeException {
        WorkerPoisonBatchException(String message) {
            super(message);
        }
    }
}
