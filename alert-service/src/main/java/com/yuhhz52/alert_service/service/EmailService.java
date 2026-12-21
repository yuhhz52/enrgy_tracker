package com.yuhhz52.alert_service.service;

import com.yuhhz52.alert_service.entity.Alert;
import com.yuhhz52.alert_service.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final AlertRepository alertRepository;

    @Value("${app.mail.from:noreply@energy-tracker.local}")
    private String fromEmail;

    public void sendEmail(String to, String subject, String body, Long userId) {
        if (to == null || to.isBlank()) {
            log.warn("Skipped sending email for userId={}: recipient email is blank", userId);
            return;
        }

        log.info("Sending email to: {}, subject: {}", to, subject);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);

        boolean sent = false;
        try {
            mailSender.send(message);
            sent = true;
            log.info("Email sent successfully to: {}", to);
        } catch (MailException e) {
            log.error("Failed to send email to: {}", to, e);
        } finally {
            Alert alert = Alert.builder()
                    .sent(sent)
                    .createdAt(LocalDateTime.now())
                    .userId(userId)
                    .build();
            alertRepository.save(alert);
        }
    }
}