package com.insurance.claims.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.claims.client.dto.CustomerSummary;

@FeignClient(
        name = "customer-service-client",
        url = "${claims.customer-service.base-url:http://localhost:8082}")
public interface CustomerClient {

    @GetMapping("/api/customers/{id}")
    CustomerSummary getCustomerById(@PathVariable("id") Long id);
}
