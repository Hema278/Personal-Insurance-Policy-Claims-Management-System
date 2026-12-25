package com.insurance.payout.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.payout.dto.DocumentResponseDTO;

@FeignClient(
        name = "document-service-client",
        url = "${payout.document-service.base-url:http://localhost:8086}")
public interface DocumentFeignClient {

    @GetMapping("/api/documents/customer/{customerId}")
    List<DocumentResponseDTO> getDocumentsByCustomerId(@PathVariable("customerId") Long customerId);
}
