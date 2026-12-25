package com.insurance.claims.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClaimAssessmentRequest {

    @NotBlank(message = "Assessment notes are required")
    private String notes;

    @NotNull(message = "Recommended settlement amount is required")
    @DecimalMin(value = "0.00", message = "Recommended settlement amount cannot be negative")
    private BigDecimal recommendedSettlementAmount;
}
