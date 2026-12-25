package com.insurance.claims.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import com.insurance.claims.client.config.FeignAuthForwardingConfig;
import com.insurance.claims.client.dto.PolicySummary;

@FeignClient(
        name = "policy-service-client",
        url = "${claims.policy-service.base-url:http://localhost:8084}",
        configuration = FeignAuthForwardingConfig.class)
public interface PolicyClient {

    @GetMapping("/api/policies/{id}")
    PolicySummary getPolicyById(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorization);
}
