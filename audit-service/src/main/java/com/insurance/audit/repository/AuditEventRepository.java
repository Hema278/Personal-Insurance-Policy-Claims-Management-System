package com.insurance.audit.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.insurance.audit.entity.AuditEvent;

public interface AuditEventRepository
        extends JpaRepository<AuditEvent, Long>,
                JpaSpecificationExecutor<AuditEvent> {

}