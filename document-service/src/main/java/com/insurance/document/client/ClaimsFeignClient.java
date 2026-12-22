package com.insurance.document.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.document.client.dto.ClaimSummary;

@FeignClient(
        name = "claims-service-client",
        url = "${document.claims-service.base-url:http://localhost:8083}")
public interface ClaimsFeignClient {

    @GetMapping("/api/claims/{id}")
    ClaimSummary getClaimById(@PathVariable("id") Long id);
}
