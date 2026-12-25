package com.insurance.audit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AuditEventRequest(

    @NotBlank
    @Size(max = 128)
    String actorId,

    @NotBlank
    @Size(max = 100)
    String action,

    @NotBlank
    @Size(max = 100)
    String resourceType,

    @NotBlank
    @Size(max = 128)
    String resourceId,

    @NotBlank
    @Pattern(regexp = "SUCCESS|FAILURE")
    String outcome,

    @Size(max = 128)
    String correlationId,

    @Size(max = 500)
    String reason

) {}