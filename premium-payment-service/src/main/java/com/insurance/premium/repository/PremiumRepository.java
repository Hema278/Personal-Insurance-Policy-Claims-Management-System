package com.insurance.premium.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.insurance.premium.entity.PremiumInvoice;

public interface PremiumRepository
        extends JpaRepository<PremiumInvoice, Long> {

}