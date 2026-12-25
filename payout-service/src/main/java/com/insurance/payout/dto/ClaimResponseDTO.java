package com.insurance.payout.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimResponseDTO {

    private Long id;
    private String claimNumber;
    private Long customerId;
    private Long policyId;
    private String description;
    private BigDecimal claimAmount;
    private LocalDate incidentDate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
