package com.insurance.claims.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.claims.client.config.FeignAuthForwardingConfig;
import com.insurance.claims.client.dto.DocumentSummary;

@FeignClient(
        name = "document-service-client",
        url = "${claims.document-service.base-url:http://localhost:8086}",
        configuration = FeignAuthForwardingConfig.class)
public interface DocumentClient {

    @PostMapping(value = "/api/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    DocumentSummary uploadDocument(
            @RequestPart("file") MultipartFile file,
            @RequestPart("customerId") Long customerId,
            @RequestPart("policyId") Long policyId,
            @RequestPart("claimId") Long claimId,
            @RequestPart("category") String category,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId);

    @GetMapping("/api/documents/customer/{customerId}")
    List<DocumentSummary> getDocumentsByCustomerId(
            @PathVariable("customerId") Long customerId,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId);

    @GetMapping("/api/documents/{id}")
    DocumentSummary getDocumentById(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId);

    @GetMapping("/api/documents/{id}/download")
    ResponseEntity<byte[]> downloadDocument(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-User-Customer-Id", required = false) Long requesterCustomerId);
}
