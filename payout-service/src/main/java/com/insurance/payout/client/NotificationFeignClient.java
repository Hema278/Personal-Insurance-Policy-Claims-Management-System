package com.insurance.payout.client;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

@FeignClient(
        name = "notification-service-client",
        url = "${payout.notification-service.base-url:http://localhost:8087}")
public interface NotificationFeignClient {

    @PostMapping("/api/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> createNotification(@RequestBody Map<String, Object> request);
}
