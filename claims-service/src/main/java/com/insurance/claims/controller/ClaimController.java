package com.insurance.claims.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.claims.dto.ClaimCreateRequest;
import com.insurance.claims.dto.ClaimResponse;
import com.insurance.claims.dto.ClaimStatusResponse;
import com.insurance.claims.dto.ClaimStatusUpdateRequest;
import com.insurance.claims.model.Claim;
import com.insurance.claims.service.ClaimService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService service;

    public ClaimController(ClaimService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse submitClaim(@Valid @RequestBody ClaimCreateRequest request) {
        Claim createdClaim = service.submitClaim(toEntity(request));
        return toResponse(createdClaim);
    }

    @GetMapping("/{id}")
    public ClaimResponse getClaimById(@PathVariable Long id) {
        return toResponse(service.getClaimById(id));
    }

    @GetMapping
    public List<ClaimResponse> getAllAuthorizedClaims(
            @RequestHeader("X-User-Role") String role) {

        return service.getAllAuthorizedClaims(role)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/customer/{customerId}")
    public List<ClaimResponse> getClaimsByCustomerId(
            @PathVariable Long customerId,
            @RequestHeader("X-User-Role") String role,
            @RequestHeader(value = "X-User-Customer-Id", required = false)
            Long requesterCustomerId) {

        return service.getClaimsByCustomerId(customerId, role, requesterCustomerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}/status")
    public ClaimStatusResponse trackClaimStatus(@PathVariable Long id) {
        Claim claim = service.getClaimById(id);
        return ClaimStatusResponse.builder()
                .claimId(claim.getId())
                .claimNumber(claim.getClaimNumber())
                .status(claim.getStatus())
                .updatedAt(claim.getUpdatedAt())
                .build();
    }

    @PatchMapping("/{id}/status")
    public ClaimResponse updateClaimStatus(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody ClaimStatusUpdateRequest request) {

        Claim updatedClaim = service.updateClaimStatus(id, request.getStatus(), role);
        return toResponse(updatedClaim);
    }

    private Claim toEntity(ClaimCreateRequest request) {
        Claim claim = new Claim();
        claim.setCustomerId(request.getCustomerId());
        claim.setPolicyId(request.getPolicyId());
        claim.setDescription(request.getDescription());
        claim.setClaimAmount(request.getClaimAmount());
        claim.setIncidentDate(request.getIncidentDate());
        return claim;
    }

    private ClaimResponse toResponse(Claim claim) {
        return ClaimResponse.builder()
                .id(claim.getId())
                .claimNumber(claim.getClaimNumber())
                .customerId(claim.getCustomerId())
                .policyId(claim.getPolicyId())
                .description(claim.getDescription())
                .claimAmount(claim.getClaimAmount())
                .incidentDate(claim.getIncidentDate())
                .status(claim.getStatus())
                .createdAt(claim.getCreatedAt())
                .updatedAt(claim.getUpdatedAt())
                .build();
    }
}
