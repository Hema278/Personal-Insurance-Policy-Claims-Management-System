package com.insurance.claims.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.insurance.claims.client.CustomerClient;
import com.insurance.claims.client.PolicyClient;
import com.insurance.claims.client.dto.PolicySummary;
import com.insurance.claims.exception.ExternalServiceException;
import com.insurance.claims.exception.InvalidClaimStateException;
import com.insurance.claims.exception.ResourceNotFoundException;
import com.insurance.claims.exception.UnauthorizedOperationException;
import com.insurance.claims.model.Claim;
import com.insurance.claims.model.ClaimStatus;
import com.insurance.claims.repository.ClaimRepository;

import feign.FeignException;

@Service
public class ClaimService {

    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "AGENT");

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(ClaimStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ClaimStatus.SUBMITTED,
                Set.of(ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.UNDER_REVIEW,
                Set.of(ClaimStatus.APPROVED, ClaimStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.APPROVED,
                Set.of(ClaimStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.REJECTED,
                Set.of(ClaimStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.CLOSED, Set.of());
    }

    private final ClaimRepository repository;
    private final CustomerClient customerClient;
    private final PolicyClient policyClient;

    public ClaimService(ClaimRepository repository,
                        CustomerClient customerClient,
                        PolicyClient policyClient) {
        this.repository = repository;
        this.customerClient = customerClient;
        this.policyClient = policyClient;
    }

    public Claim submitClaim(Claim claim) {
        assertCustomerExists(claim.getCustomerId());
        assertPolicyValidForCustomer(
                claim.getPolicyId(), claim.getCustomerId());

        claim.setId(null);
        claim.setClaimNumber(generateUniqueClaimNumber());
        claim.setStatus(ClaimStatus.SUBMITTED);

        return repository.save(claim);
    }

    public Claim getClaimById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Claim not found for id: " + id));
    }

    public List<Claim> getAllAuthorizedClaims(String role) {
        assertStaffRole(role);
        return repository.findAll();
    }

    public List<Claim> getClaimsByCustomerId(Long customerId,
                                             String role,
                                             Long requesterCustomerId) {
        if (isStaff(role)) {
            return repository.findByCustomerId(customerId);
        }

        if ("CUSTOMER".equalsIgnoreCase(role)
                && requesterCustomerId != null
                && customerId.equals(requesterCustomerId)) {
            return repository.findByCustomerId(customerId);
        }

        throw new UnauthorizedOperationException(
                "Not authorized to view claims for this customer");
    }

    public ClaimStatus trackClaimStatus(Long id) {
        return getClaimById(id).getStatus();
    }

    public Claim updateClaimStatus(Long id,
                                   ClaimStatus targetStatus,
                                   String role) {
        assertStaffRole(role);

        Claim claim = getClaimById(id);
        ClaimStatus currentStatus = claim.getStatus();

        if (currentStatus == targetStatus) {
            return claim;
        }

        Set<ClaimStatus> nextStatuses = ALLOWED_TRANSITIONS.get(currentStatus);
        if (nextStatuses == null || !nextStatuses.contains(targetStatus)) {
            throw new InvalidClaimStateException(
                    "Invalid status transition from " + currentStatus
                            + " to " + targetStatus);
        }

        claim.setStatus(targetStatus);
        return repository.save(claim);
    }

    private String generateUniqueClaimNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = "CLM-" + UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase();

            if (!repository.existsByClaimNumber(candidate)) {
                return candidate;
            }
        }

        throw new InvalidClaimStateException("Unable to generate a unique claim number");
    }

    private void assertStaffRole(String role) {
        if (!isStaff(role)) {
            throw new UnauthorizedOperationException(
                    "This operation requires ADMIN or AGENT role");
        }
    }

    private boolean isStaff(String role) {
        return role != null && STAFF_ROLES.contains(role.toUpperCase());
    }

    private void assertCustomerExists(Long customerId) {
        try {
            customerClient.getCustomerById(customerId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Customer not found for id: " + customerId);
        } catch (FeignException ex) {
            throw new ExternalServiceException(
                    "Unable to validate customer details");
        }
    }

    private void assertPolicyValidForCustomer(Long policyId, Long customerId) {
        try {
            PolicySummary policy = policyClient.getPolicyById(policyId);
            if (policy == null || policy.getCustomerId() == null) {
                throw new ExternalServiceException("Policy details are incomplete");
            }

            if (!customerId.equals(policy.getCustomerId())) {
                throw new ExternalServiceException(
                        "Policy does not belong to the provided customer");
            }
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Policy not found for id: " + policyId);
        } catch (FeignException ex) {
            throw new ExternalServiceException(
                    "Unable to validate policy details");
        }
    }
}
