package com.yuhhz52.insight_service.service;

import com.yuhhz52.insight_service.client.UsageClient;
import com.yuhhz52.insight_service.dto.DeviceDto;
import com.yuhhz52.insight_service.dto.InsightDto;
import com.yuhhz52.insight_service.dto.UsageDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class InsightService {

    private final UsageClient usageClient;
    private final OllamaChatModel ollamaChatModel;

    public InsightService(UsageClient usageClient, OllamaChatModel ollamaChatModel) {
        this.usageClient = usageClient;
        this.ollamaChatModel = ollamaChatModel;
    }

    public InsightDto getSavingsTips(Long userId) {
        final UsageDto usageData = usageClient.getXDaysUsageForUser(userId, 3);
        double totalUsage = calculateTotalUsage(usageData);

        log.info("Calling Ollama for userId {} with total usage {}", userId, totalUsage);

        String prompt = String.format(
                "My total energy consumption over the past 3 days is %.2f kWh. "
                        + "Give exactly 3 concise, practical energy-saving tips in bullet points "
                        + "(under 80 words total). Do not add comparisons or disclaimers.",
                totalUsage
        );

        return callOllamaAndBuildDto(userId, totalUsage, prompt);
    }

    public InsightDto getOverview(Long userId) {
        final UsageDto usageData = usageClient.getXDaysUsageForUser(userId, 3);
        double totalUsage = calculateTotalUsage(usageData);

        log.info("Calling Ollama for userId {} with total usage {}", userId, totalUsage);

        String prompt = "Analyse the following energy usage data and provide a "
                + "concise overview with actionable insights. "
                + "This data is the aggregate data for the past 3 days. "
                + "Usage Data: \n" + usageData.devices();

        return callOllamaAndBuildDto(userId, totalUsage, prompt);
    }

    private double calculateTotalUsage(UsageDto usageData) {
        double rawTotal = usageData.devices().stream()
                .mapToDouble(DeviceDto::energyConsumed)
                .sum();
        return Math.round(rawTotal * 100.0) / 100.0;
    }

    private InsightDto callOllamaAndBuildDto(Long userId, double totalUsage, String prompt) {
        ChatResponse response = ollamaChatModel.call(
                Prompt.builder()
                        .content(prompt)
                        .build());

        return InsightDto.builder()
                .userId(userId)
                .tips(response.getResult().getOutput().getText())
                .energyUsage(totalUsage)
                .build();
    }
}