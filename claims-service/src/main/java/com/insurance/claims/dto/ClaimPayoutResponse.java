package com.insurance.claims.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimPayoutResponse {

    private Long payoutId;
    private String payoutReference;
    private String payoutStatus;
    private String transactionReference;
}
