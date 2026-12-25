package com.insurance.document.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.document.client.ClaimsFeignClient;
import com.insurance.document.client.CustomerFeignClient;
import com.insurance.document.client.PolicyFeignClient;
import com.insurance.document.client.dto.ClaimSummary;
import com.insurance.document.client.dto.PolicySummary;
import com.insurance.document.dto.DocumentRequestDTO;
import com.insurance.document.dto.DocumentResponseDTO;
import com.insurance.document.entity.Document;
import com.insurance.document.entity.MalwareScanStatus;
import com.insurance.document.exception.ExternalServiceException;
import com.insurance.document.exception.InvalidDocumentException;
import com.insurance.document.exception.MalwareDetectedException;
import com.insurance.document.exception.ResourceNotFoundException;
import com.insurance.document.exception.UnauthorizedOperationException;
import com.insurance.document.repository.DocumentRepository;
import com.insurance.document.security.MalwareScanResult;
import com.insurance.document.security.MalwareScanner;
import com.insurance.document.storage.FileStorageService;
import com.insurance.document.storage.StoredFileInfo;

import feign.FeignException;

@Service
public class DocumentServiceImpl implements DocumentService {

    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "AGENT", "SERVICE");

    private final DocumentRepository repository;
    private final CustomerFeignClient customerClient;
    private final PolicyFeignClient policyClient;
    private final ClaimsFeignClient claimsClient;
    private final FileStorageService fileStorageService;
    private final MalwareScanner malwareScanner;

    public DocumentServiceImpl(
            DocumentRepository repository,
            CustomerFeignClient customerClient,
            PolicyFeignClient policyClient,
            ClaimsFeignClient claimsClient,
            FileStorageService fileStorageService,
            MalwareScanner malwareScanner) {

        this.repository = repository;
        this.customerClient = customerClient;
        this.policyClient = policyClient;
        this.claimsClient = claimsClient;
        this.fileStorageService = fileStorageService;
        this.malwareScanner = malwareScanner;
    }

    @Override
    public DocumentResponseDTO uploadDocument(
            MultipartFile file,
            DocumentRequestDTO request,
            String role,
            Long requesterCustomerId,
            String uploadedBy) {

        validateUploadAuthorization(request.getCustomerId(), role, requesterCustomerId);
        assertCustomerExists(request.getCustomerId());
        assertPolicyBelongsToCustomer(request.getPolicyId(), request.getCustomerId());

        if (request.getClaimId() != null) {
            assertClaimBelongsToCustomerAndPolicy(
                    request.getClaimId(), request.getCustomerId(), request.getPolicyId());
        }

        byte[] content = readFileBytes(file);
        MalwareScanResult scanResult = malwareScanner.scan(
                content, file.getOriginalFilename(), file.getContentType());

        if (scanResult.status() == MalwareScanStatus.INFECTED) {
            throw new MalwareDetectedException("File blocked due to malware indicator");
        }

        StoredFileInfo storedFile = fileStorageService.store(file, content);

        Document saved = repository.save(Document.builder()
                .documentCode(generateDocumentCode())
                .customerId(request.getCustomerId())
                .policyId(request.getPolicyId())
                .claimId(request.getClaimId())
                .category(request.getCategory().trim())
                .originalFileName(file.getOriginalFilename())
                .storedFileName(storedFile.storedFileName())
                .contentType(storedFile.contentType())
                .fileSize(storedFile.fileSize())
                .checksumSha256(storedFile.checksumSha256())
                .malwareScanStatus(scanResult.status())
                .malwareScanDetails(scanResult.details())
                .uploadedBy(uploadedBy)
                .build());

        return toResponse(saved);
    }

    @Override
    public DocumentResponseDTO getDocumentMetadata(Long id, String role, Long requesterCustomerId) {
        Document document = getDocumentById(id);
        assertAuthorized(document, role, requesterCustomerId);
        return toResponse(document);
    }

    @Override
    public DocumentDownload downloadDocument(Long id, String role, Long requesterCustomerId) {
        Document document = getDocumentById(id);
        assertAuthorized(document, role, requesterCustomerId);

        Resource fileResource = fileStorageService.loadAsResource(document.getStoredFileName());
        return new DocumentDownload(toResponse(document), fileResource);
    }

    @Override
    public List<DocumentResponseDTO> getDocumentsByCustomer(
            Long customerId,
            String role,
            Long requesterCustomerId) {

        if (isCustomer(role) && (requesterCustomerId == null || !requesterCustomerId.equals(customerId))) {
            throw new UnauthorizedOperationException(
                    "Customers can only view their own documents");
        }

        if (!isCustomer(role) && !isStaff(role)) {
            throw new UnauthorizedOperationException("Unsupported role for this operation");
        }

        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public void deleteDocument(Long id, String role, Long requesterCustomerId) {
        Document document = getDocumentById(id);
        assertAuthorized(document, role, requesterCustomerId);

        repository.delete(document);
        fileStorageService.delete(document.getStoredFileName());
    }

    @Override
    public DocumentResponseDTO rescanDocument(Long id, String role, Long requesterCustomerId) {
        Document document = getDocumentById(id);
        assertAuthorized(document, role, requesterCustomerId);

        Resource resource = fileStorageService.loadAsResource(document.getStoredFileName());
        byte[] bytes;
        try {
            bytes = resource.getInputStream().readAllBytes();
        } catch (IOException ex) {
            throw new InvalidDocumentException("Unable to read stored file for malware rescan");
        }

        MalwareScanResult scanResult = malwareScanner.scan(
                bytes, document.getOriginalFileName(), document.getContentType());

        document.setMalwareScanStatus(scanResult.status());
        document.setMalwareScanDetails(scanResult.details());
        document.setUpdatedAt(LocalDateTime.now());

        return toResponse(repository.save(document));
    }

    private Document getDocumentById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found for id: " + id));
    }

    private void validateUploadAuthorization(Long customerId, String role, Long requesterCustomerId) {
        if (isStaff(role)) {
            return;
        }

        if (isCustomer(role) && requesterCustomerId != null && requesterCustomerId.equals(customerId)) {
            return;
        }

        throw new UnauthorizedOperationException("Not authorized to upload for this customer");
    }

    private void assertAuthorized(Document document, String role, Long requesterCustomerId) {
        if (isStaff(role)) {
            return;
        }

        if (isCustomer(role)
                && requesterCustomerId != null
                && requesterCustomerId.equals(document.getCustomerId())) {
            return;
        }

        throw new UnauthorizedOperationException("Not authorized to access this document");
    }

    private boolean isStaff(String role) {
        return role != null && STAFF_ROLES.contains(role.toUpperCase());
    }

    private boolean isCustomer(String role) {
        return role != null && "CUSTOMER".equalsIgnoreCase(role);
    }

    private void assertCustomerExists(Long customerId) {
        try {
            customerClient.getCustomerById(customerId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Customer not found for id: " + customerId);
        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to validate customer details");
        }
    }

    private void assertPolicyBelongsToCustomer(Long policyId, Long customerId) {
        try {
            PolicySummary policy = policyClient.getPolicyById(policyId);
            if (policy == null || policy.getCustomerId() == null) {
                throw new ExternalServiceException("Policy details are incomplete");
            }
            if (!customerId.equals(policy.getCustomerId())) {
                throw new InvalidDocumentException("Policy does not belong to provided customer");
            }
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Policy not found for id: " + policyId);
        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to validate policy details");
        }
    }

    private void assertClaimBelongsToCustomerAndPolicy(Long claimId, Long customerId, Long policyId) {
        try {
            ClaimSummary claim = claimsClient.getClaimById(claimId);
            if (claim == null || claim.getCustomerId() == null || claim.getPolicyId() == null) {
                throw new ExternalServiceException("Claim details are incomplete");
            }
            if (!customerId.equals(claim.getCustomerId()) || !policyId.equals(claim.getPolicyId())) {
                throw new InvalidDocumentException(
                        "Claim does not match customer and policy ownership");
            }
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Claim not found for id: " + claimId);
        } catch (FeignException ex) {
            throw new ExternalServiceException("Unable to validate claim details");
        }
    }

    private byte[] readFileBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new InvalidDocumentException("Unable to read uploaded file");
        }
    }

    private String generateDocumentCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (!repository.existsByDocumentCode(candidate)) {
                return candidate;
            }
        }
        throw new InvalidDocumentException("Unable to generate a unique document code");
    }

    private DocumentResponseDTO toResponse(Document document) {
        return DocumentResponseDTO.builder()
                .id(document.getId())
                .documentCode(document.getDocumentCode())
                .customerId(document.getCustomerId())
                .policyId(document.getPolicyId())
                .claimId(document.getClaimId())
                .category(document.getCategory())
                .originalFileName(document.getOriginalFileName())
                .contentType(document.getContentType())
                .fileSize(document.getFileSize())
                .checksumSha256(document.getChecksumSha256())
                .malwareScanStatus(document.getMalwareScanStatus())
                .malwareScanDetails(document.getMalwareScanDetails())
                .uploadedBy(document.getUploadedBy())
                .createdAt(document.getCreatedAt())
                .updatedAt(document.getUpdatedAt())
                .build();
    }
}
