package com.insurance.payout.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.payout.dto.PayoutRequestDTO;
import com.insurance.payout.dto.PayoutResponseDTO;
import com.insurance.payout.dto.PayoutStatusDTO;
import com.insurance.payout.service.PayoutService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payouts")
public class PayoutController {

    private final PayoutService payoutService;

    public PayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PayoutResponseDTO createPayout(@Valid @RequestBody PayoutRequestDTO request) {
        return payoutService.createPayout(request);
    }

    @GetMapping("/{id}")
    public PayoutResponseDTO getPayoutById(@PathVariable Long id) {
        return payoutService.getPayoutById(id);
    }

    @GetMapping("/reference/{payoutReference}")
    public PayoutResponseDTO getPayoutByReference(@PathVariable String payoutReference) {
        return payoutService.getPayoutByReference(payoutReference);
    }

    @GetMapping("/claim/{claimId}")
    public List<PayoutResponseDTO> getPayoutsByClaim(@PathVariable Long claimId) {
        return payoutService.getPayoutsByClaimId(claimId);
    }

    @GetMapping("/{id}/status")
    public PayoutStatusDTO getPayoutStatus(@PathVariable Long id) {
        return payoutService.getPayoutStatus(id);
    }
}
