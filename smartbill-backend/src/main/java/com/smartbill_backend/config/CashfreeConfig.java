
package com.smartbill_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Configuration
public class CashfreeConfig {

    @Value("${cashfree.base-url}")
    private String baseUrl;

    @Value("${cashfree.client-id:}")
    private String clientId;

    @Value("${cashfree.client-secret:}")
    private String clientSecret;

    @Value("${cashfree.api-version}")
    private String apiVersion;

    @Bean
    public RestClient cashfreeRestClient() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("x-api-version", apiVersion)
                .defaultHeader("Accept", "application/json");

        // Add credentials only when configured.
        if (StringUtils.hasText(clientId)) {
            builder.defaultHeader("x-client-id", clientId);
        }

        if (StringUtils.hasText(clientSecret)) {
            builder.defaultHeader("x-client-secret", clientSecret);
        }

        return builder.build();
    }
}
