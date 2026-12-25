package com.insurance.payout.client;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

@FeignClient(
        name = "audit-service-client",
        url = "${payout.audit-service.base-url:http://localhost:8089}")
public interface AuditFeignClient {

    @PostMapping("/api/audit/events")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> createEvent(@RequestBody Map<String, Object> request);
}
