package com.yuhhz52.alert_service.service;

import com.yuhhz52.kafka.event.AlertingEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class AlertService {

    private final EmailService emailService;

    @KafkaListener(topics = "energy-alerts", groupId = "alert-service")
    public void energyUsageAlert(AlertingEvent event) {
        log.info("Received energy usage alert for userId={}", event.getUserId());

        String subject = "Energy Usage Alert for User: " + event.getUserId();
        String message = """
                Alert: %s
                Threshold: %s
                Energy Consumed: %s
                """.formatted(
                event.getMessage(),
                event.getThreshold(),
                event.getEnergyConsumed()
        );

        emailService.sendEmail(event.getEmail(), subject, message, event.getUserId());
    }
}