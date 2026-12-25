package com.insurance.payout.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.payout.dto.ClaimResponseDTO;

@FeignClient(
        name = "claims-service-client",
        url = "${payout.claims-service.base-url:http://localhost:8083}")
public interface ClaimsFeignClient {

    @GetMapping("/api/claims/{id}")
    ClaimResponseDTO getClaimById(@PathVariable("id") Long id);
}
