package com.insurance.policy.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateQuoteRequest(
        @NotNull(message = "Customer ID is required")
        Long customerId,

        @NotBlank(message = "Product ID is required")
        String productId,

        @NotNull(message = "Coverage amount is required")
        @DecimalMin(value = "1000.00", message = "Coverage amount must be at least 1000")
        BigDecimal coverageAmount) {
}
