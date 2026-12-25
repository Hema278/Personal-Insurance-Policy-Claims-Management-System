package com.insurance.premium.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.insurance.premium.entity.PremiumInvoice;
import com.insurance.premium.service.PremiumService;

@RestController
@RequestMapping("/api/premiums")
public class PremiumController {

    private final PremiumService service;

    public PremiumController(PremiumService service) {
        this.service = service;
    }

    @PostMapping("/invoices")
    public ResponseEntity<PremiumInvoice> createPremium(
            @RequestBody PremiumInvoice premium) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createPremium(premium));
    }

    @GetMapping("/invoices")
    public List<PremiumInvoice> getAllPremiums() {
        return service.getAllPremiums();
    }

    @GetMapping("/invoices/{id}")
    public PremiumInvoice getPremiumById(@PathVariable Long id) {
        return service.getPremiumById(id);
    }

    @PostMapping("/invoices/{id}/payments")
    public PremiumInvoice payPremium(@PathVariable Long id) {
        return service.payPremium(id);
    }
}