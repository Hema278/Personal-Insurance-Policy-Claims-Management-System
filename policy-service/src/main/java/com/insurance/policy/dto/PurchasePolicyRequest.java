package com.insurance.policy.dto;

import jakarta.validation.constraints.NotBlank;

public record PurchasePolicyRequest(
        @NotBlank(message = "Quote ID is required")
        String quoteId) {
}
