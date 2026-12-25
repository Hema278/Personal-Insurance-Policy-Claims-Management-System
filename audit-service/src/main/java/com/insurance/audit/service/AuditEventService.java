package com.insurance.audit.service;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.insurance.audit.dto.AuditEventRequest;
import com.insurance.audit.entity.AuditEvent;
import com.insurance.audit.repository.AuditEventRepository;

@Service
public class AuditEventService {

    private final AuditEventRepository repository;

    public AuditEventService(
            AuditEventRepository repository) {

        this.repository = repository;
    }

    // Create a new audit event
    @Transactional
    public AuditEvent createEvent(
            AuditEventRequest request) {

        AuditEvent event = new AuditEvent();

        event.setActorId(request.actorId());
        event.setAction(request.action());
        event.setResourceType(request.resourceType());
        event.setResourceId(request.resourceId());
        event.setOutcome(request.outcome());
        event.setCorrelationId(request.correlationId());
        event.setReason(request.reason());

        return repository.save(event);
    }

    // Get audit event by ID
    @Transactional(readOnly = true)
    public AuditEvent getEvent(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Audit event not found"));
    }

    // Search audit events
    @Transactional(readOnly = true)
    public Page<AuditEvent> searchEvents(
            String actorId,
            String action,
            String resourceType,
            String resourceId,
            String correlationId,
            Instant from,
            Instant to,
            int page,
            int size) {

        if (from != null && to != null
                && from.isAfter(to)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "From date must be before to date");
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(
                    Sort.Direction.DESC,
                    "occurredAt",
                    "id"
                )
        );

        Specification<AuditEvent> spec =
                (root, query, cb) -> cb.conjunction();

        // Filter by actor ID
        if (actorId != null && !actorId.isBlank()) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.equal(
                        root.get("actorId"),
                        actorId));
        }

        // Filter by action
        if (action != null && !action.isBlank()) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.equal(
                        root.get("action"),
                        action));
        }

        // Filter by resource type
        if (resourceType != null
                && !resourceType.isBlank()) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.equal(
                        root.get("resourceType"),
                        resourceType));
        }

        // Filter by resource ID
        if (resourceId != null
                && !resourceId.isBlank()) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.equal(
                        root.get("resourceId"),
                        resourceId));
        }

        // Filter by correlation ID
        if (correlationId != null
                && !correlationId.isBlank()) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.equal(
                        root.get("correlationId"),
                        correlationId));
        }

        // Filter from date
        if (from != null) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.greaterThanOrEqualTo(
                        root.get("occurredAt"),
                        from));
        }

        // Filter to date
        if (to != null) {

            spec = spec.and(
                (root, query, cb) ->
                    cb.lessThanOrEqualTo(
                        root.get("occurredAt"),
                        to));
        }

        return repository.findAll(spec, pageable);
    }
}
