package com.insurance.policy.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.policy.entity.PolicyQuote;

public interface PolicyQuoteRepository
        extends JpaRepository<PolicyQuote, Long> {

    Optional<PolicyQuote> findByQuoteId(String quoteId);
}
