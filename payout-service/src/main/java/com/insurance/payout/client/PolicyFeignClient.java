package com.insurance.payout.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.payout.dto.PolicyResponseDTO;

@FeignClient(
        name = "policy-service-client",
        url = "${payout.policy-service.base-url:http://localhost:8084}")
public interface PolicyFeignClient {

    @GetMapping("/api/policies/{id}")
    PolicyResponseDTO getPolicyById(@PathVariable("id") Long id);
}
