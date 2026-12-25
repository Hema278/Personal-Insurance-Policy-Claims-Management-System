package com.insurance.notification.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.insurance.notification.entity.Notification;
import com.insurance.notification.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "http://localhost:5173")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Notification> createNotification(
            @RequestBody Notification notification) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createNotification(notification));
    }

    @GetMapping
    public List<Notification> getAllNotifications() {

        return service.getAllNotifications();
    }

    @GetMapping("/customer/{customerId}")
    public List<Notification> getByCustomer(
            @PathVariable Long customerId) {

        return service.getNotificationsByCustomer(customerId);
    }

    @PutMapping("/{id}/read")
    public Notification markAsRead(@PathVariable Long id) {

        return service.markAsRead(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(
            @PathVariable Long id) {

        service.deleteNotification(id);

        return ResponseEntity.noContent().build();
    }
}