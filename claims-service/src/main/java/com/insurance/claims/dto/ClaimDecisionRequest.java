package com.insurance.claims.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClaimDecisionRequest {

    @NotBlank(message = "Decision is required")
    @Pattern(regexp = "APPROVED|PARTIAL|REJECTED", message = "Decision must be APPROVED, PARTIAL, or REJECTED")
    private String decision;

    @NotBlank(message = "Reason is required")
    private String reason;

    @NotNull(message = "Approved amount is required")
    @DecimalMin(value = "0.00", message = "Approved amount cannot be negative")
    private BigDecimal approvedAmount;
}
