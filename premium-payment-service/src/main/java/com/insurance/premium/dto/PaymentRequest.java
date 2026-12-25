package com.insurance.premium.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PaymentRequest(

    @NotBlank
    @Pattern(regexp = "UPI|CARD|NET_BANKING")
    String paymentMethod

) {}