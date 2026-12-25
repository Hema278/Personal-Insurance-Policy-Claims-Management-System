package com.insurance.document.controller;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.document.dto.DocumentRequestDTO;
import com.insurance.document.dto.DocumentResponseDTO;
import com.insurance.document.exception.InvalidDocumentException;
import com.insurance.document.service.DocumentDownload;
import com.insurance.document.service.DocumentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','AGENT','CUSTOMER','SERVICE')")
    public DocumentResponseDTO uploadDocument(
            @RequestPart("file") MultipartFile file,
            @Valid @ModelAttribute DocumentRequestDTO request,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId,
            Authentication authentication) {

        String role = resolveRole(authentication);
        Long customerId = resolveRequesterCustomerId(role, requesterCustomerId);

        return documentService.uploadDocument(
                file,
                request,
                role,
                customerId,
                authentication.getName());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','AGENT','CUSTOMER','SERVICE')")
    public DocumentResponseDTO getDocumentMetadata(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId,
            Authentication authentication) {

        String role = resolveRole(authentication);
        Long customerId = resolveRequesterCustomerId(role, requesterCustomerId);

        return documentService.getDocumentMetadata(id, role, customerId);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyRole('ADMIN','AGENT','CUSTOMER','SERVICE')")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId,
            Authentication authentication) {

        String role = resolveRole(authentication);
        Long customerId = resolveRequesterCustomerId(role, requesterCustomerId);

        DocumentDownload download = documentService.downloadDocument(id, role, customerId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(download.metadata().getOriginalFileName())
                                .build()
                                .toString())
                .contentType(MediaType.parseMediaType(download.metadata().getContentType()))
                .contentLength(download.metadata().getFileSize())
                .body(download.resource());
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('ADMIN','AGENT','CUSTOMER','SERVICE')")
    public List<DocumentResponseDTO> getDocumentsByCustomer(
            @PathVariable Long customerId,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId,
            Authentication authentication) {

        String role = resolveRole(authentication);
        Long requesterId = resolveRequesterCustomerId(role, requesterCustomerId);

        return documentService.getDocumentsByCustomer(customerId, role, requesterId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','AGENT','CUSTOMER','SERVICE')")
    public void deleteDocument(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId,
            Authentication authentication) {

        String role = resolveRole(authentication);
        Long requesterId = resolveRequesterCustomerId(role, requesterCustomerId);

        documentService.deleteDocument(id, role, requesterId);
    }

    @PatchMapping("/{id}/rescan")
    @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
    public DocumentResponseDTO rescanDocument(
            @PathVariable Long id,
            Authentication authentication) {

        String role = resolveRole(authentication);
        return documentService.rescanDocument(id, role, null);
    }

    private String resolveRole(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities() == null) {
            throw new InvalidDocumentException("Authentication context is missing");
        }

        return authentication.getAuthorities()
                .stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority().replace("ROLE_", ""))
                .findFirst()
                .orElseThrow(() -> new InvalidDocumentException("User role is not available"));
    }

    private Long resolveRequesterCustomerId(String role, Long requesterCustomerId) {
        if ("CUSTOMER".equalsIgnoreCase(role) && requesterCustomerId == null) {
            throw new InvalidDocumentException(
                    "X-User-Customer-Id header is required for customer operations");
        }
        return requesterCustomerId;
    }
}
