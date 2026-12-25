package com.insurance.payout.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.insurance.payout.entity.PayoutStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayoutResponseDTO {

    private Long id;
    private String payoutReference;
    private Long claimId;
    private Long customerId;
    private Long policyId;
    private BigDecimal approvedAmount;
    private BigDecimal payoutAmount;
    private String currency;
    private String paymentMethod;
    private String paymentDestinationReference;
    private PayoutStatus payoutStatus;
    private String transactionReference;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime processedAt;
}
