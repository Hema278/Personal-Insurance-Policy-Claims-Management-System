package com.insurance.payout.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.payout.client.AuditFeignClient;
import com.insurance.payout.client.ClaimsFeignClient;
import com.insurance.payout.client.CustomerFeignClient;
import com.insurance.payout.client.DocumentFeignClient;
import com.insurance.payout.client.NotificationFeignClient;
import com.insurance.payout.client.PolicyFeignClient;
import com.insurance.payout.client.PremiumPaymentFeignClient;
import com.insurance.payout.dto.ClaimResponseDTO;
import com.insurance.payout.dto.CustomerResponseDTO;
import com.insurance.payout.dto.PayoutRequestDTO;
import com.insurance.payout.dto.PayoutResponseDTO;
import com.insurance.payout.dto.PayoutStatusDTO;
import com.insurance.payout.dto.PolicyResponseDTO;
import com.insurance.payout.dto.PremiumInvoiceResponseDTO;
import com.insurance.payout.entity.Payout;
import com.insurance.payout.entity.PayoutStatus;
import com.insurance.payout.entity.PayoutTransaction;
import com.insurance.payout.exception.ClaimNotApprovedException;
import com.insurance.payout.exception.DuplicatePayoutException;
import com.insurance.payout.exception.PayoutNotFoundException;
import com.insurance.payout.exception.PayoutProcessingException;
import com.insurance.payout.gateway.PayoutGateway;
import com.insurance.payout.repository.PayoutRepository;
import com.insurance.payout.repository.PayoutTransactionRepository;

@Service
public class PayoutServiceImpl implements PayoutService {

    private static final String APPROVED = "APPROVED";
    private static final String ACTIVE = "ACTIVE";

    private final PayoutRepository payoutRepository;
    private final PayoutTransactionRepository payoutTransactionRepository;
    private final ClaimsFeignClient claimsFeignClient;
    private final CustomerFeignClient customerFeignClient;
    private final PolicyFeignClient policyFeignClient;
    private final DocumentFeignClient documentFeignClient;
    private final PremiumPaymentFeignClient premiumPaymentFeignClient;
    private final NotificationFeignClient notificationFeignClient;
    private final AuditFeignClient auditFeignClient;
    private final PayoutGateway payoutGateway;

    public PayoutServiceImpl(
            PayoutRepository payoutRepository,
            PayoutTransactionRepository payoutTransactionRepository,
            ClaimsFeignClient claimsFeignClient,
            CustomerFeignClient customerFeignClient,
            PolicyFeignClient policyFeignClient,
            DocumentFeignClient documentFeignClient,
            PremiumPaymentFeignClient premiumPaymentFeignClient,
            NotificationFeignClient notificationFeignClient,
            AuditFeignClient auditFeignClient,
            PayoutGateway payoutGateway) {

        this.payoutRepository = payoutRepository;
        this.payoutTransactionRepository = payoutTransactionRepository;
        this.claimsFeignClient = claimsFeignClient;
        this.customerFeignClient = customerFeignClient;
        this.policyFeignClient = policyFeignClient;
        this.documentFeignClient = documentFeignClient;
        this.premiumPaymentFeignClient = premiumPaymentFeignClient;
        this.notificationFeignClient = notificationFeignClient;
        this.auditFeignClient = auditFeignClient;
        this.payoutGateway = payoutGateway;
    }

    @Override
    @Transactional
    public PayoutResponseDTO createPayout(PayoutRequestDTO request) {
        ClaimResponseDTO claim = claimsFeignClient.getClaimById(request.getClaimId());
        if (claim == null || claim.getId() == null) {
            throw new PayoutProcessingException("Claim lookup failed for id: " + request.getClaimId());
        }

        if (!APPROVED.equalsIgnoreCase(claim.getStatus())) {
            throw new ClaimNotApprovedException("Claim is not approved for payout: " + claim.getId());
        }

        if (payoutRepository.existsByClaimIdAndPayoutStatusIn(
                claim.getId(),
                List.of(PayoutStatus.INITIATED, PayoutStatus.PROCESSING, PayoutStatus.SUCCESS))) {
            throw new DuplicatePayoutException("Payout already exists for claim id: " + claim.getId());
        }

        CustomerResponseDTO customer = customerFeignClient.getCustomerById(claim.getCustomerId());
        PolicyResponseDTO policy = policyFeignClient.getPolicyById(claim.getPolicyId());

        if (policy == null || policy.getId() == null) {
            throw new PayoutProcessingException("Policy lookup failed for id: " + claim.getPolicyId());
        }

        if (!ACTIVE.equalsIgnoreCase(policy.getStatus())) {
            throw new PayoutProcessingException("Policy is not active: " + policy.getPolicyNumber());
        }

        if (customer == null || customer.getId() == null) {
            throw new PayoutProcessingException("Customer lookup failed for id: " + claim.getCustomerId());
        }

        validatePayoutAmount(request.getPayoutAmount(), claim.getClaimAmount());

        // Read-only checks to align with existing service contracts before paying out.
        documentFeignClient.getDocumentsByCustomerId(customer.getId());
        premiumPaymentFeignClient.getAllInvoices()
                .stream()
                .filter(invoice -> policy.getId().equals(invoice.getPolicyId()))
                .forEach(this::validateInvoiceState);

        Payout payout = Payout.builder()
                .payoutReference(generatePayoutReference())
                .claimId(claim.getId())
                .customerId(claim.getCustomerId())
                .policyId(claim.getPolicyId())
                .approvedAmount(claim.getClaimAmount())
                .payoutAmount(request.getPayoutAmount())
                .currency(request.getCurrency().toUpperCase(Locale.ROOT))
                .paymentMethod(request.getPaymentMethod())
                .paymentDestinationReference(request.getPaymentDestinationReference())
                .payoutStatus(PayoutStatus.PROCESSING)
                .build();

        Payout savedPayout = payoutRepository.save(payout);

        PayoutGateway.GatewayResult gatewayResult = payoutGateway.processPayout(
                savedPayout.getPayoutReference(),
                savedPayout.getPayoutAmount(),
                savedPayout.getCurrency(),
                savedPayout.getPaymentMethod(),
                savedPayout.getPaymentDestinationReference());

        if (!gatewayResult.success()) {
            savedPayout.setPayoutStatus(PayoutStatus.FAILED);
            savedPayout.setFailureReason(gatewayResult.failureReason());
            savedPayout.setProcessedAt(LocalDateTime.now());
            payoutRepository.save(savedPayout);
            saveTransaction(savedPayout, gatewayResult.transactionReference(), gatewayResult.failureReason());
            publishAudit(savedPayout, "FAILURE", gatewayResult.failureReason());
            throw new PayoutProcessingException("Payout processing failed: " + gatewayResult.failureReason());
        }

        savedPayout.setPayoutStatus(PayoutStatus.SUCCESS);
        savedPayout.setTransactionReference(gatewayResult.transactionReference());
        savedPayout.setProcessedAt(LocalDateTime.now());
        payoutRepository.save(savedPayout);

        saveTransaction(savedPayout, gatewayResult.transactionReference(), "Payout completed successfully");
        publishNotification(savedPayout, customer.getName());
        publishAudit(savedPayout, "SUCCESS", null);

        return toResponse(savedPayout);
    }

    @Override
    @Transactional(readOnly = true)
    public PayoutResponseDTO getPayoutById(Long id) {
        return toResponse(findPayoutById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PayoutResponseDTO getPayoutByReference(String payoutReference) {
        Payout payout = payoutRepository.findByPayoutReference(payoutReference)
                .orElseThrow(() -> new PayoutNotFoundException("Payout not found for reference: " + payoutReference));
        return toResponse(payout);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PayoutResponseDTO> getPayoutsByClaimId(Long claimId) {
        return payoutRepository.findByClaimId(claimId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PayoutStatusDTO getPayoutStatus(Long id) {
        Payout payout = findPayoutById(id);
        return PayoutStatusDTO.builder()
                .payoutId(payout.getId())
                .payoutReference(payout.getPayoutReference())
                .payoutStatus(payout.getPayoutStatus())
                .transactionReference(payout.getTransactionReference())
                .failureReason(payout.getFailureReason())
                .processedAt(payout.getProcessedAt())
                .updatedAt(payout.getUpdatedAt())
                .build();
    }

    private Payout findPayoutById(Long id) {
        return payoutRepository.findById(id)
                .orElseThrow(() -> new PayoutNotFoundException("Payout not found for id: " + id));
    }

    private void saveTransaction(Payout payout, String transactionReference, String remarks) {
        payoutTransactionRepository.save(PayoutTransaction.builder()
                .payoutId(payout.getId())
                .transactionReference(transactionReference == null ? "N/A" : transactionReference)
                .payoutStatus(payout.getPayoutStatus())
                .remarks(remarks)
                .build());
    }

    private void publishNotification(Payout payout, String customerName) {
        notificationFeignClient.createNotification(Map.of(
                "customerId", payout.getCustomerId(),
                "title", "Claim payout processed",
                "message", "Payout " + payout.getPayoutReference() + " has been credited for " + customerName,
                "type", "PAYOUT",
                "status", "UNREAD"));
    }

    private void publishAudit(Payout payout, String outcome, String reason) {
        auditFeignClient.createEvent(Map.of(
                "actorId", "payout-service",
                "action", "PAYOUT_CREATE",
                "resourceType", "PAYOUT",
                "resourceId", payout.getPayoutReference(),
                "outcome", outcome,
                "correlationId", payout.getPayoutReference(),
                "reason", reason == null ? "N/A" : reason));
    }

    private void validatePayoutAmount(BigDecimal payoutAmount, BigDecimal approvedAmount) {
        if (payoutAmount == null || payoutAmount.signum() <= 0) {
            throw new PayoutProcessingException("Payout amount must be greater than zero");
        }
        if (approvedAmount == null || approvedAmount.signum() <= 0) {
            throw new PayoutProcessingException("Claim approved amount is invalid");
        }
        if (payoutAmount.compareTo(approvedAmount) > 0) {
            throw new PayoutProcessingException("Payout amount cannot exceed approved claim amount");
        }
    }

    private void validateInvoiceState(PremiumInvoiceResponseDTO invoice) {
        if (invoice.getStatus() != null && "PENDING".equalsIgnoreCase(invoice.getStatus())) {
            throw new PayoutProcessingException(
                    "Cannot process payout while premium invoice is pending for policy id: " + invoice.getPolicyId());
        }
    }

    private String generatePayoutReference() {
        return "PAYOUT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private PayoutResponseDTO toResponse(Payout payout) {
        return PayoutResponseDTO.builder()
                .id(payout.getId())
                .payoutReference(payout.getPayoutReference())
                .claimId(payout.getClaimId())
                .customerId(payout.getCustomerId())
                .policyId(payout.getPolicyId())
                .approvedAmount(payout.getApprovedAmount())
                .payoutAmount(payout.getPayoutAmount())
                .currency(payout.getCurrency())
                .paymentMethod(payout.getPaymentMethod())
                .paymentDestinationReference(payout.getPaymentDestinationReference())
                .payoutStatus(payout.getPayoutStatus())
                .transactionReference(payout.getTransactionReference())
                .failureReason(payout.getFailureReason())
                .createdAt(payout.getCreatedAt())
                .updatedAt(payout.getUpdatedAt())
                .processedAt(payout.getProcessedAt())
                .build();
    }
}
