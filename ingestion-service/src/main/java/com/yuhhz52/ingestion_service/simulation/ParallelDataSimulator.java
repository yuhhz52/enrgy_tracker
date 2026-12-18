package com.yuhhz52.ingestion_service.simulation;

import com.yuhhz52.ingestion_service.dto.EnergyUsageDto;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ThreadPoolExecutor;

@Slf4j
@Component
@ConditionalOnProperty(name = "simulation.parallel.enabled", havingValue = "true")
public class ParallelDataSimulator implements CommandLineRunner {

    private final RestClient restClient = RestClient.create();

    @Value("${simulation.parallel-threads:4}")
    private int parallelThreads;

    @Value("${simulation.requests-per-interval:10}")
    private int requestsPerInterval;

    @Value("${simulation.endpoint}")
    private String ingestionEndpoint;

    @Value("${simulation.device.min-id:1}")
    private long minDeviceId;

    @Value("${simulation.device.max-id:200}")
    private long maxDeviceId;

    private final ExecutorService executorService;

    public ParallelDataSimulator() {
        this.executorService = Executors.newCachedThreadPool();
    }

    @Override
    public void run(String... args) {
        log.info("ParallelDataSimulator started... threads={}, requests={}, endpoint={}, deviceId=[{}..{}]",
                parallelThreads, requestsPerInterval, ingestionEndpoint, minDeviceId, maxDeviceId);
        ((ThreadPoolExecutor) executorService).setCorePoolSize(parallelThreads);
    }

    @Scheduled(
            initialDelayString = "${simulation.initial-delay-ms:1000}",
            fixedDelayString = "${simulation.fixed-delay-ms:5000}"
    )
    public void sendMockData() {
        int batchSize = requestsPerInterval / parallelThreads;
        int remainder = requestsPerInterval % parallelThreads;

        for (int i = 0; i < parallelThreads; i++) {
            int requestsForThread = batchSize + (i < remainder ? 1 : 0);
            executorService.submit(() -> {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                for (int j = 0; j < requestsForThread; j++) {
                    EnergyUsageDto dto = EnergyUsageDto.builder()
                            .deviceId(random.nextLong(minDeviceId, maxDeviceId + 1))
                            .energyConsumed(Math.round(random.nextDouble(0.0, 2.0) * 100.0) / 100.0)
                            .timestamp(Instant.now())
                            .build();
                    try {
                        restClient.post()
                                .uri(ingestionEndpoint)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(dto)
                                .retrieve()
                                .toBodilessEntity();

                        log.info("Sent mock data: {}", dto);
                    } catch (Exception e) {
                        log.error("Failed to send data: {}", e.getMessage());
                    }
                }
            });
        }
    }

    @PreDestroy
    public void shutdown() {
        executorService.shutdown();
        log.info("ParallelDataSimulator shut down.");
    }
}