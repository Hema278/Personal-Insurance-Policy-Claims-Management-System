package com.insurance.payout.config;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import feign.Logger;
import feign.RequestInterceptor;

@Configuration
public class FeignConfig {

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    @Bean
    public RequestInterceptor basicAuthRequestInterceptor() {
        String token = Base64.getEncoder().encodeToString("admin:admin123".getBytes(StandardCharsets.UTF_8));
        return template -> template.header("Authorization", "Basic " + token);
    }
}
