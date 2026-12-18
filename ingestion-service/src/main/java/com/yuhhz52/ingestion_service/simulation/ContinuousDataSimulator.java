package com.yuhhz52.ingestion_service.simulation;

import com.yuhhz52.ingestion_service.dto.EnergyUsageDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Random;

@Slf4j
@Component
@ConditionalOnProperty(name = "simulation.continuous.enabled", havingValue = "true")
public class ContinuousDataSimulator implements CommandLineRunner {

    private final RestClient restClient = RestClient.create();
    private final Random random = new Random();

    @Value("${simulation.endpoint}")
    private String ingestionEndpoint;

    @Value("${simulation.device.min-id}")
    private long minDeviceId;

    @Value("${simulation.device.max-id}")
    private long maxDeviceId;

    @Value("${simulation.requests-per-interval:1}")
    private int requestsPerInterval;

    @Override
    public void run(String... args) {
        log.info("ContinuousDataSimulator started... endpoint={}, deviceId=[{}..{}]",
                ingestionEndpoint, minDeviceId, maxDeviceId);
    }

    @Scheduled(
            initialDelayString = "${simulation.initial-delay-ms}",
            fixedDelayString = "${simulation.fixed-delay-ms}"
    )
    public void sendMockData() {
        for (int i = 0; i < requestsPerInterval; i++) {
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
    }
}