package com.insurance.document.dto;

import java.time.LocalDateTime;

import com.insurance.document.entity.MalwareScanStatus;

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
    private String checksumSha256;
    private MalwareScanStatus malwareScanStatus;
    private String malwareScanDetails;
    private String uploadedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
