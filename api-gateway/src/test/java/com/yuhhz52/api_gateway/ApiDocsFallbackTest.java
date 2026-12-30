package com.yuhhz52.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "keycloak.auth.jwk-set-uri=http://localhost:1/certs"
}, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiDocsFallbackTest {

    @LocalServerPort
    private int port;

    @Test
    void docsReturnEmptyOpenApiSpecWhenDownstreamIsDown() {
        RestClient client = RestClient.create();
        for (String path : new String[] {
                "/docs/user-service/v3/api-docs",
                "/docs/device-service/v3/api-docs",
                "/docs/ingestion-service/v3/api-docs",
                "/docs/usage-service/v3/api-docs",
                "/docs/insight-service/v3/api-docs",
                "/fallback/api-docs"
        }) {
            String body = client.get()
                    .uri("http://localhost:" + port + path)
                    .retrieve()
                    .body(String.class);
            assertTrue(body.contains("\"openapi\":\"3.1.0\""), path + " returned: " + body);
            assertTrue(body.contains("\"paths\":{}"), path + " returned: " + body);
        }
    }
}
