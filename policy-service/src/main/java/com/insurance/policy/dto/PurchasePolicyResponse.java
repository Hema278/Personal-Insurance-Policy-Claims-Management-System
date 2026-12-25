package com.insurance.policy.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchasePolicyResponse(
        Long id,
        String policyNumber,
        Long customerId,
        String policyType,
        BigDecimal premiumAmount,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        String paymentStatus,
        String quoteId) {
}
