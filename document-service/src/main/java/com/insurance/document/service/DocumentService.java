package com.insurance.document.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.insurance.document.dto.DocumentRequestDTO;
import com.insurance.document.dto.DocumentResponseDTO;

public interface DocumentService {

    DocumentResponseDTO uploadDocument(
            MultipartFile file,
            DocumentRequestDTO request,
            String role,
            Long requesterCustomerId,
            String uploadedBy);

    DocumentResponseDTO getDocumentMetadata(
            Long id,
            String role,
            Long requesterCustomerId);

    DocumentDownload downloadDocument(
            Long id,
            String role,
            Long requesterCustomerId);

    List<DocumentResponseDTO> getDocumentsByCustomer(
            Long customerId,
            String role,
            Long requesterCustomerId);

    void deleteDocument(
            Long id,
            String role,
            Long requesterCustomerId);

    DocumentResponseDTO rescanDocument(
            Long id,
            String role,
            Long requesterCustomerId);
}
