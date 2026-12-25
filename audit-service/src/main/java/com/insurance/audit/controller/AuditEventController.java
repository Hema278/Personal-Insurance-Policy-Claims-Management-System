package com.insurance.audit.controller;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.insurance.audit.dto.AuditEventRequest;
import com.insurance.audit.entity.AuditEvent;
import com.insurance.audit.service.AuditEventService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/audit/events")
public class AuditEventController {

    private final AuditEventService service;

    public AuditEventController(
            AuditEventService service) {

        this.service = service;
    }

    // Create audit event
    @PostMapping
    public ResponseEntity<AuditEvent> createEvent(
            @Valid @RequestBody AuditEventRequest request) {

        AuditEvent event = service.createEvent(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(event);
    }

    // Get audit event by ID
    @GetMapping("/{id}")
    public AuditEvent getEvent(
            @PathVariable Long id) {

        return service.getEvent(id);
    }

    // Search audit events
    @GetMapping
    public Page<AuditEvent> searchEvents(

            @RequestParam(required = false)
            String actorId,

            @RequestParam(required = false)
            String action,

            @RequestParam(required = false)
            String resourceType,

            @RequestParam(required = false)
            String resourceId,

            @RequestParam(required = false)
            String correlationId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return service.searchEvents(
                actorId,
                action,
                resourceType,
                resourceId,
                correlationId,
                from,
                to,
                page,
                size);
    }
}