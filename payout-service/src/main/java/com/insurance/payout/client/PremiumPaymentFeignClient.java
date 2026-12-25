package com.insurance.payout.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.insurance.payout.dto.PremiumInvoiceResponseDTO;

@FeignClient(
        name = "premium-payment-service-client",
        url = "${payout.premium-payment-service.base-url:http://localhost:8088}")
public interface PremiumPaymentFeignClient {

    @GetMapping("/api/premiums/invoices")
    List<PremiumInvoiceResponseDTO> getAllInvoices();
}
