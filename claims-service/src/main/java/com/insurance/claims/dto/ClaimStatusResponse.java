package com.insurance.claims.dto;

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
public class ClaimStatusResponse {

    private Long claimId;
    private String claimNumber;
    private ClaimStatus status;
    private LocalDateTime updatedAt;
}
