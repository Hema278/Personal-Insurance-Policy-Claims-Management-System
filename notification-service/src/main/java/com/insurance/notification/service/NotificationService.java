package com.insurance.notification.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.insurance.notification.entity.Notification;
import com.insurance.notification.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public Notification createNotification(Notification notification) {

        notification.setId(null);
        notification.setStatus("UNREAD");

        return repository.save(notification);
    }

    public List<Notification> getAllNotifications() {

        return repository.findAll();
    }

    public List<Notification> getNotificationsByCustomer(Long customerId) {

        return repository.findByCustomerId(customerId);
    }

    public Notification markAsRead(Long id) {

        Notification notification = repository.findById(id)
                .orElseThrow(() ->
                    new RuntimeException("Notification not found"));

        notification.setStatus("READ");

        return repository.save(notification);
    }

    public void deleteNotification(Long id) {

        repository.deleteById(id);
    }
}