package com.insurance.claims.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.insurance.claims.model.ClaimStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClaimResponse {

    private Long id;
    private String claimNumber;
    private Long customerId;
    private Long policyId;
    private String description;
    private BigDecimal claimAmount;
    private LocalDate incidentDate;
    private ClaimStatus status;
    private String assessmentNotes;
    private BigDecimal recommendedSettlementAmount;
    private String decision;
    private String decisionReason;
    private BigDecimal approvedAmount;
    private LocalDateTime assessedAt;
    private LocalDateTime decidedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
