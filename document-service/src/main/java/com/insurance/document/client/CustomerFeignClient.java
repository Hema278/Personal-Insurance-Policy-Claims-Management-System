package com.insurance.document.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.insurance.document.client.config.FeignAuthForwardingConfig;
import com.insurance.document.client.dto.CustomerSummary;

@FeignClient(
        name = "customer-service-client",
        url = "${document.customer-service.base-url:http://localhost:8082}",
        configuration = FeignAuthForwardingConfig.class)
public interface CustomerFeignClient {

    @GetMapping("/api/customers/{id}")
    CustomerSummary getCustomerById(@PathVariable("id") Long id);
}
