package com.insurance.policy.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import com.insurance.policy.client.config.FeignAuthForwardingConfig;
import com.insurance.policy.client.dto.CustomerSummary;

import java.util.Map;

@FeignClient(
        name = "customerClient",
        url = "${policy.customer-service.base-url}",
        configuration = FeignAuthForwardingConfig.class)
public interface CustomerClient {

    @GetMapping("/api/customers/{id}")
    CustomerSummary getCustomerById(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorization);

    @GetMapping("/api/customers/me")
    CustomerSummary getMyProfile(
            @RequestHeader("Authorization") String authorization);

    @GetMapping("/api/auth/me")
    Map<String, Object> getAuthenticatedUser(
            @RequestHeader("Authorization") String authorization);
}
