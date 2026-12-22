package com.insurance.document.client.dto;

import lombok.Data;

@Data
public class ClaimSummary {
    private Long id;
    private Long customerId;
    private Long policyId;
    private String status;
}
