package com.insurance.claims.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import com.insurance.claims.client.config.FeignAuthForwardingConfig;
import com.insurance.claims.client.dto.CustomerSummary;

@FeignClient(
        name = "customer-service-client",
        url = "${claims.customer-service.base-url:http://localhost:8082}",
        configuration = FeignAuthForwardingConfig.class)
public interface CustomerClient {

    @GetMapping("/api/customers/me")
    CustomerSummary getMyProfile(
            @RequestHeader("Authorization") String authorization);

    @GetMapping("/api/customers/{id}")
    CustomerSummary getCustomerById(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorization);
}
