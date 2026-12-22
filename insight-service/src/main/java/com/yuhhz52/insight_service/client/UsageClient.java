package com.yuhhz52.insight_service.client;

import com.yuhhz52.insight_service.dto.UsageDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class UsageClient {

    private final RestClient restClient;

    public UsageClient(RestClient.Builder builder, @Value("${usage.service.url}") String baseUrl) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .build();
    }

    public UsageDto getXDaysUsageForUser(Long userId, int days) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/{userId}")
                        .queryParam("days", days)
                        .build(userId))
                .retrieve()
                .body(UsageDto.class);
    }
}
