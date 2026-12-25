package com.insurance.document.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.document.client.config.FeignAuthForwardingConfig;
import com.insurance.document.client.dto.PolicySummary;

@FeignClient(
        name = "policy-service-client",
        url = "${document.policy-service.base-url:http://localhost:8084}",
        configuration = FeignAuthForwardingConfig.class)
public interface PolicyFeignClient {

    @GetMapping("/api/policies/{id}")
    PolicySummary getPolicyById(@PathVariable("id") Long id);
}
