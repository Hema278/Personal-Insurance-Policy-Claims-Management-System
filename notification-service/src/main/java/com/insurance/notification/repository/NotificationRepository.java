package com.insurance.notification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.notification.entity.Notification;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByCustomerId(Long customerId);
}