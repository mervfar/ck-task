package com.checkout.payment.gateway.common.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class ApplicationConfiguration {

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder,
            @Value("${bank.base-url}") String baseUrl,
            @Value("${bank.connect-timeout}") Duration connectTimeout,
            @Value("${bank.read-timeout}") Duration readTimeout) {
        return builder
                .rootUri(baseUrl)
                .setConnectTimeout(connectTimeout)
                .setReadTimeout(readTimeout)
                .build();
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

}
