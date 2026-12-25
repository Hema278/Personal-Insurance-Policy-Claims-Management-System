package com.insurance.claims.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import com.insurance.claims.client.CustomerClient;
import com.insurance.claims.client.DocumentClient;
import com.insurance.claims.client.PayoutClient;
import com.insurance.claims.client.PolicyClient;
import com.insurance.claims.client.dto.DocumentSummary;
import com.insurance.claims.client.dto.PayoutRequest;
import com.insurance.claims.client.dto.PayoutResponse;
import com.insurance.claims.client.dto.PolicySummary;
import com.insurance.claims.dto.ClaimAssessmentRequest;
import com.insurance.claims.dto.ClaimDecisionRequest;
import com.insurance.claims.dto.ClaimPayoutRequest;
import com.insurance.claims.dto.ClaimPayoutResponse;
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
    private final DocumentClient documentClient;
    private final PayoutClient payoutClient;

    @Value("${claims.document-service.username:admin}")
    private String documentServiceUsername;

    @Value("${claims.document-service.password:admin123}")
    private String documentServicePassword;

    public ClaimService(ClaimRepository repository,
                        CustomerClient customerClient,
                        PolicyClient policyClient,
                        DocumentClient documentClient,
                        PayoutClient payoutClient) {
        this.repository = repository;
        this.customerClient = customerClient;
        this.policyClient = policyClient;
        this.documentClient = documentClient;
        this.payoutClient = payoutClient;
    }

    public Claim submitClaim(
            Claim claim,
            String role,
            Long requesterCustomerId,
            String authorization) {

        Long trustedCustomerId = resolveTrustedCustomerId(role, requesterCustomerId, authorization);

        if ("CUSTOMER".equalsIgnoreCase(role)) {
            if (!trustedCustomerId.equals(claim.getCustomerId())) {
                throw new UnauthorizedOperationException(
                        "Customers can only submit claims for themselves");
            }
        }

        assertCustomerExists(claim.getCustomerId(), authorization);
        assertPolicyValidForCustomer(
                claim.getPolicyId(), claim.getCustomerId(), authorization);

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

    public DocumentSummary uploadClaimDocument(
            Long claimId,
            org.springframework.web.multipart.MultipartFile file,
            String category,
            String role,
            Long requesterCustomerId,
            String authorization) {

        Long trustedCustomerId = resolveTrustedCustomerId(role, requesterCustomerId, authorization);

        Claim claim = getClaimById(claimId);
        assertCustomerScope(claim, role, trustedCustomerId);
        String documentServiceAuthorization = resolveDocumentServiceAuthorization(authorization);

        try {
            return documentClient.uploadDocument(
                    file,
                    claim.getCustomerId(),
                    claim.getPolicyId(),
                    claim.getId(),
                    category,
                    documentServiceAuthorization,
                    requesterCustomerId);
        } catch (FeignException ex) {
            throw new ExternalServiceException(
                    "Unable to upload claim document: document-service returned " + ex.status());
        }
    }

    public List<DocumentSummary> getClaimDocuments(
            Long claimId,
            String role,
            Long requesterCustomerId,
            String authorization) {

        Long trustedCustomerId = resolveTrustedCustomerId(role, requesterCustomerId, authorization);

        Claim claim = getClaimById(claimId);
        assertCustomerScope(claim, role, trustedCustomerId);
        String documentServiceAuthorization = resolveDocumentServiceAuthorization(authorization);

        try {
            List<DocumentSummary> customerDocuments = documentClient.getDocumentsByCustomerId(
                    claim.getCustomerId(),
                    documentServiceAuthorization,
                    trustedCustomerId);

            return customerDocuments.stream()
                    .filter(document -> claim.getId().equals(document.getClaimId()))
                    .toList();
        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to load claim documents");
        }
    }

    public ResponseEntity<byte[]> downloadClaimDocument(
            Long claimId,
            Long documentId,
            String role,
            Long requesterCustomerId,
            String authorization) {

        Long trustedCustomerId = resolveTrustedCustomerId(role, requesterCustomerId, authorization);

        Claim claim = getClaimById(claimId);
        assertCustomerScope(claim, role, trustedCustomerId);
        String documentServiceAuthorization = resolveDocumentServiceAuthorization(authorization);

        try {
            DocumentSummary document = documentClient.getDocumentById(
                    documentId,
                    documentServiceAuthorization,
                    trustedCustomerId);

            if (document == null || !claimId.equals(document.getClaimId())) {
                throw new ResourceNotFoundException("Document not found for claim id: " + claimId);
            }

            ResponseEntity<byte[]> response = documentClient.downloadDocument(
                    documentId,
                    documentServiceAuthorization,
                    trustedCustomerId);

            HttpHeaders headers = new HttpHeaders();
            headers.putAll(response.getHeaders());
            if (headers.getFirst(HttpHeaders.CONTENT_DISPOSITION) == null) {
                headers.set(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + document.getOriginalFileName() + "\"");
            }

            return ResponseEntity
                    .status(response.getStatusCode())
                    .headers(headers)
                    .body(response.getBody());
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Document not found for id: " + documentId);
        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to download claim document");
        }
    }

    public Claim assessClaim(
            Long claimId,
            ClaimAssessmentRequest request,
            String role,
            String authorization) {

        assertStaffRole(role);
        Claim claim = getClaimById(claimId);

        if (claim.getStatus() == ClaimStatus.REJECTED || claim.getStatus() == ClaimStatus.CLOSED) {
            throw new InvalidClaimStateException("Claim cannot be assessed in current status");
        }

        ensureClaimHasCleanDocuments(claim, authorization);

        claim.setAssessmentNotes(request.getNotes().trim());
        claim.setRecommendedSettlementAmount(request.getRecommendedSettlementAmount());
        claim.setAssessedAt(LocalDateTime.now());
        claim.setStatus(ClaimStatus.UNDER_REVIEW);

        return repository.save(claim);
    }

    public Claim decideClaim(
            Long claimId,
            ClaimDecisionRequest request,
            String role,
            String authorization) {

        assertStaffRole(role);
        Claim claim = getClaimById(claimId);

        if (claim.getStatus() == ClaimStatus.CLOSED) {
            throw new InvalidClaimStateException("Closed claims cannot be decided");
        }

        ensureClaimHasCleanDocuments(claim, authorization);

        String decision = request.getDecision().toUpperCase(Locale.ROOT);
        BigDecimal approvedAmount = request.getApprovedAmount();
        BigDecimal claimAmount = claim.getClaimAmount();

        if (approvedAmount.compareTo(claimAmount) > 0) {
            throw new InvalidClaimStateException("Approved amount cannot exceed claim amount");
        }

        if ("APPROVED".equals(decision)) {
            if (approvedAmount.signum() <= 0) {
                throw new InvalidClaimStateException("Approved amount must be greater than zero");
            }
            claim.setStatus(ClaimStatus.APPROVED);
        } else if ("PARTIAL".equals(decision)) {
            if (approvedAmount.signum() <= 0) {
                throw new InvalidClaimStateException("Approved amount must be greater than zero");
            }
            claim.setStatus(ClaimStatus.APPROVED);
        } else if ("REJECTED".equals(decision)) {
            if (approvedAmount.signum() != 0) {
                throw new InvalidClaimStateException("Approved amount must be 0 for rejected claims");
            }
            claim.setStatus(ClaimStatus.REJECTED);
        }

        claim.setDecision(decision);
        claim.setDecisionReason(request.getReason().trim());
        claim.setApprovedAmount(approvedAmount);
        claim.setDecidedAt(LocalDateTime.now());

        return repository.save(claim);
    }

    public ClaimPayoutResponse triggerClaimPayout(
            Long claimId,
            ClaimPayoutRequest request,
            String role,
            String authorization) {

        assertStaffRole(role);
        Claim claim = getClaimById(claimId);

        if (claim.getStatus() != ClaimStatus.APPROVED || claim.getApprovedAmount() == null
                || claim.getApprovedAmount().signum() <= 0) {
            throw new InvalidClaimStateException("Only approved claims with approved amount can be paid out");
        }

        if (request.getPayoutAmount().compareTo(claim.getApprovedAmount()) > 0) {
            throw new InvalidClaimStateException("Payout amount cannot exceed approved claim amount");
        }

        try {
            List<PayoutResponse> existingPayouts = payoutClient.getPayoutsByClaimId(claimId, authorization);
            boolean duplicateExists = existingPayouts.stream()
                    .map(PayoutResponse::getPayoutStatus)
                    .filter(status -> status != null)
                    .map(status -> status.toUpperCase(Locale.ROOT))
                    .anyMatch(status -> Set.of("INITIATED", "PROCESSING", "SUCCESS").contains(status));

            if (duplicateExists) {
                throw new InvalidClaimStateException("Payout already exists for this claim");
            }

            PayoutResponse payout = payoutClient.createPayout(
                    PayoutRequest.builder()
                            .claimId(claimId)
                            .payoutAmount(request.getPayoutAmount())
                            .currency(request.getCurrency())
                            .paymentMethod(request.getPaymentMethod())
                            .paymentDestinationReference(request.getPaymentDestinationReference())
                            .build(),
                    authorization);

            return ClaimPayoutResponse.builder()
                    .payoutId(payout.getId())
                    .payoutReference(payout.getPayoutReference())
                    .payoutStatus(payout.getPayoutStatus())
                    .transactionReference(payout.getTransactionReference())
                    .build();

        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to process payout for claim");
        }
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

    private void assertCustomerExists(Long customerId, String authorization) {
        try {
            customerClient.getCustomerById(customerId, authorization);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Customer not found for id: " + customerId);
        } catch (FeignException ex) {
            throw new ExternalServiceException(
                    "Unable to validate customer details");
        }
    }

    private void assertPolicyValidForCustomer(Long policyId, Long customerId, String authorization) {
        try {
            PolicySummary policy = policyClient.getPolicyById(policyId, authorization);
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

    private void assertCustomerScope(Claim claim, String role, Long requesterCustomerId) {
        if ("CUSTOMER".equalsIgnoreCase(role)
                && (requesterCustomerId == null || !requesterCustomerId.equals(claim.getCustomerId()))) {
            throw new UnauthorizedOperationException("Not authorized to modify this claim");
        }
    }

    private Long resolveTrustedCustomerId(String role, Long requesterCustomerId, String authorization) {
        if (!"CUSTOMER".equalsIgnoreCase(role)) {
            return requesterCustomerId;
        }

        if (requesterCustomerId == null) {
            throw new UnauthorizedOperationException(
                    "Customer context is required for customer operations");
        }

        try {
            Long authenticatedCustomerId = customerClient.getMyProfile(authorization).getId();
            if (authenticatedCustomerId == null || !authenticatedCustomerId.equals(requesterCustomerId)) {
                throw new UnauthorizedOperationException(
                        "Customer identity does not match authenticated user");
            }
            return authenticatedCustomerId;
        } catch (FeignException ex) {
            throw new UnauthorizedOperationException(
                    "Unable to verify authenticated customer identity");
        }
    }

    private void ensureClaimHasCleanDocuments(Claim claim, String authorization) {
        String documentServiceAuthorization = resolveDocumentServiceAuthorization(authorization);

        try {
            List<DocumentSummary> documents = documentClient.getDocumentsByCustomerId(
                    claim.getCustomerId(),
                    documentServiceAuthorization,
                    claim.getCustomerId());

            List<DocumentSummary> claimDocuments = documents.stream()
                    .filter(document -> claim.getId().equals(document.getClaimId()))
                    .toList();

            if (claimDocuments.isEmpty()) {
                throw new InvalidClaimStateException("At least one claim document is required");
            }

            boolean blockedDocumentExists = claimDocuments.stream()
                    .map(DocumentSummary::getMalwareScanStatus)
                    .filter(status -> status != null)
                    .map(status -> status.toUpperCase(Locale.ROOT))
                    .anyMatch(status -> "INFECTED".equals(status));

            if (blockedDocumentExists) {
                throw new InvalidClaimStateException(
                        "Claim contains infected documents and cannot be processed");
            }
        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to validate claim documents");
        }
    }

    private String resolveDocumentServiceAuthorization(String incomingAuthorization) {
        if (documentServiceUsername == null || documentServiceUsername.isBlank()
                || documentServicePassword == null || documentServicePassword.isBlank()) {
            return incomingAuthorization;
        }

        String credentials = documentServiceUsername + ":" + documentServicePassword;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }
}
