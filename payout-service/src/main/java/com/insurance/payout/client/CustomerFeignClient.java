package com.insurance.payout.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.payout.dto.CustomerResponseDTO;

@FeignClient(
        name = "customer-service-client",
        url = "${payout.customer-service.base-url:http://localhost:8082}")
public interface CustomerFeignClient {

    @GetMapping("/api/customers/{id}")
    CustomerResponseDTO getCustomerById(@PathVariable("id") Long id);
}
