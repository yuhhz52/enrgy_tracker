package com.yuhhz52.api_gateway.route;

import org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;

import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;

@Configuration
public class ApiDocsFallbackRoute {

    public static final String FALLBACK_PATH = "/fallback/api-docs";

    private static final String UNAVAILABLE_SPEC = """
            {"openapi":"3.1.0","info":{"title":"Service unavailable","description":"Downstream OpenAPI endpoint is not reachable.","version":"0"},"paths":{}}
            """;

    @Bean
    public RouterFunction<ServerResponse> apiDocsFallback() {
        return GatewayRouterFunctions.route("api-docs-fallback")
                .route(RequestPredicates.path(FALLBACK_PATH),
                        request -> unavailableSpec())
                .build();
    }

    static ServerResponse unavailableSpec() {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(UNAVAILABLE_SPEC);
    }
}
