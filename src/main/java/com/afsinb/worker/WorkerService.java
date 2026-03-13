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

    private long jobsProcessed = 0;
    private long jobsFailed = 0;
    private long processingTime = 0;

    @Scheduled(fixedRate = 5000)
    public void processJobs() {
        try {
            long startTime = System.currentTimeMillis();

            log.info("Processing batch of jobs...");

            for (int i = 0; i < 10; i++) {
                // INTENTIONAL BUG #2: Adding to memory leak every iteration
                memoryLeak.add("Job_" + UUID.randomUUID().toString());

                // INTENTIONAL BUG #3: Simulated slow processing
                if (i % 3 == 0) {
                    Thread.sleep(100); // Simulate slow job
                }

                jobsProcessed++;
            }

            processingTime = System.currentTimeMillis() - startTime;
            log.info("Batch processing completed. Time: {}ms, Memory leak size: {}", processingTime, memoryLeak.size());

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
}
