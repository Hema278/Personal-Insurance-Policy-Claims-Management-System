package com.insurance.document.client.dto;

import lombok.Data;

@Data
public class PolicySummary {
    private Long id;
    private Long customerId;
    private String policyNumber;
    private String status;
}
