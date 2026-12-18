package com.yuhhz52.ingestion_service.service;

import com.yuhhz52.ingestion_service.dto.EnergyUsageDto;
import com.yuhhz52.kafka.event.EnergyUsageEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class IngestionService {

    private final KafkaTemplate<String, EnergyUsageEvent> kafkaTemplate;

    public IngestionService(KafkaTemplate<String, EnergyUsageEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void ingestEnergyUsage(EnergyUsageDto energyUsageEvent) {
        //Convert DTO to Event and send to Kafka topic
        EnergyUsageEvent event = EnergyUsageEvent.builder()
                .deviceId(energyUsageEvent.deviceId())
                .energyConsumed(energyUsageEvent.energyConsumed())
                .timestamp(energyUsageEvent.timestamp())
                .build();

        kafkaTemplate.send("energy-usage-topic", event);
        log.info("Ingested energy usage event: {}", event);
    }

}
