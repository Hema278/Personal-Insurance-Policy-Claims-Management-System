package com.insurance.payout.dto;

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
public class PayoutStatusDTO {

    private Long payoutId;
    private String payoutReference;
    private PayoutStatus payoutStatus;
    private String transactionReference;
    private String failureReason;
    private LocalDateTime processedAt;
    private LocalDateTime updatedAt;
}
