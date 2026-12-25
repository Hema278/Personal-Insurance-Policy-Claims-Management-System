package com.insurance.policy.dto;

import java.math.BigDecimal;
import java.util.List;

public record InsuranceProductDto(
        String productId,
        String name,
        BigDecimal minCoverageAmount,
        BigDecimal maxCoverageAmount,
        String premiumInformation,
        String coverageLimits,
        List<String> exclusions) {
}
