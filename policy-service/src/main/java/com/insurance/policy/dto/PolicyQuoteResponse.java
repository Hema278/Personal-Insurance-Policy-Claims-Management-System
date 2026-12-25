package com.insurance.policy.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PolicyQuoteResponse(
        String quoteId,
        Long customerId,
        String productId,
        String productName,
        BigDecimal coverageAmount,
        BigDecimal estimatedPremium,
        String assumptions,
        LocalDateTime expiresAt) {
}
