package com.insurance.claims.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.insurance.claims.client.config.FeignAuthForwardingConfig;
import com.insurance.claims.client.dto.PayoutRequest;
import com.insurance.claims.client.dto.PayoutResponse;

@FeignClient(
        name = "payout-service-client",
        url = "${claims.payout-service.base-url:http://localhost:8085}",
        configuration = FeignAuthForwardingConfig.class)
public interface PayoutClient {

    @PostMapping("/api/payouts")
    PayoutResponse createPayout(
            @RequestBody PayoutRequest request,
            @RequestHeader("Authorization") String authorization);

    @GetMapping("/api/payouts/claim/{claimId}")
    List<PayoutResponse> getPayoutsByClaimId(
            @PathVariable("claimId") Long claimId,
            @RequestHeader("Authorization") String authorization);
}
