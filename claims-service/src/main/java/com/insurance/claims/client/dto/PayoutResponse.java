package com.insurance.claims.client.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PayoutResponse {

    private Long id;
    private String payoutReference;
    private Long claimId;
    private BigDecimal payoutAmount;
    private String payoutStatus;
    private String transactionReference;
}
