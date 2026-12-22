package com.insurance.claims.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.claims.model.Claim;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    List<Claim> findByCustomerId(Long customerId);

    boolean existsByClaimNumber(String claimNumber);
}
