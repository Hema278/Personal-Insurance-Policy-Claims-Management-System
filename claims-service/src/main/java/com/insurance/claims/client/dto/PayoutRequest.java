package com.insurance.claims.client.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayoutRequest {

    private Long claimId;
    private BigDecimal payoutAmount;
    private String currency;
    private String paymentMethod;
    private String paymentDestinationReference;
}
