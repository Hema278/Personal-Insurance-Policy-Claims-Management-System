package com.insurance.payout.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponseDTO {

    private Long id;
    private String documentCode;
    private Long customerId;
    private Long policyId;
    private Long claimId;
    private String category;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private String malwareScanStatus;
    private String uploadedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
