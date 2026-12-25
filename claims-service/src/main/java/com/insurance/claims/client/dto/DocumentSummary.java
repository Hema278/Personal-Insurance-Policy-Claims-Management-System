package com.insurance.claims.client.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DocumentSummary {

    private Long id;
    private String documentCode;
    private Long customerId;
    private Long policyId;
    private Long claimId;
    private String category;
    private String originalFileName;
    private String malwareScanStatus;
    private String malwareScanDetails;
}
