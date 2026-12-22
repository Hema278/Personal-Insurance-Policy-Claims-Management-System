package com.insurance.document.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.document.entity.Document;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    Optional<Document> findByDocumentCode(String documentCode);

    boolean existsByDocumentCode(String documentCode);
}
