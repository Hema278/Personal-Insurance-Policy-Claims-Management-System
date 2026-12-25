package com.insurance.premium.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.premium.entity.PremiumInvoice;
import com.insurance.premium.repository.PremiumRepository;

@Service
public class PremiumService {

    private final PremiumRepository repository;

    public PremiumService(PremiumRepository repository) {
        this.repository = repository;
    }

    public PremiumInvoice createPremium(PremiumInvoice premium) {

        if (premium.getPolicyId() == null ||
            premium.getAmount() == null ||
            premium.getAmount().signum() <= 0 ||
            premium.getDueDate() == null) {
            throw new IllegalArgumentException("Invalid premium details");
        }

        premium.setId(null);
        premium.setStatus("PENDING");

        return repository.save(premium);
    }

    public List<PremiumInvoice> getAllPremiums() {
        return repository.findAll();
    }

    public PremiumInvoice getPremiumById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                    new IllegalArgumentException("Premium not found"));
    }

    @Transactional
    public PremiumInvoice payPremium(Long id) {

        PremiumInvoice premium = getPremiumById(id);

        if (!"PENDING".equals(premium.getStatus())) {
            throw new IllegalStateException(
                "Premium is not pending");
        }

        premium.setStatus("PAID");

        return repository.save(premium);
    }
}