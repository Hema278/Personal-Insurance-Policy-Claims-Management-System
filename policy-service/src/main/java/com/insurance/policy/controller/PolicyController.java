package com.insurance.policy.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.insurance.policy.dto.CreateQuoteRequest;
import com.insurance.policy.dto.InsuranceProductDto;
import com.insurance.policy.dto.PolicyQuoteResponse;
import com.insurance.policy.dto.PurchasePolicyRequest;
import com.insurance.policy.dto.PurchasePolicyResponse;
import com.insurance.policy.entity.Policy;
import com.insurance.policy.service.PolicyService;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyService service;

    public PolicyController(PolicyService service) {
        this.service = service;
    }

    // Product Catalog
    @GetMapping("/products")
    public List<InsuranceProductDto> getProducts() {
        return service.getProducts();
    }

    // Generate Quote
    @PostMapping("/quotes")
    @ResponseStatus(HttpStatus.CREATED)
    public PolicyQuoteResponse createQuote(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CreateQuoteRequest request) {

        return service.createQuote(request, authorization);
    }

    // Purchase Policy (quote-based)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchasePolicyResponse purchasePolicy(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody PurchasePolicyRequest request) {

        return service.purchasePolicy(request, authorization);
    }

    // Legacy Create Policy (staff only)
    @PostMapping("/legacy")
    @ResponseStatus(HttpStatus.CREATED)
    public Policy createPolicyLegacy(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody Policy policy) {

        return service.createPolicy(policy, authorization);
    }

    // Get My Policies
    @GetMapping("/me")
    public List<Policy> getMyPolicies(
            @RequestHeader("Authorization") String authorization) {

        return service.getMyPolicies(authorization);
    }

    // Get All Policies
    @GetMapping
    public List<Policy> getAllPolicies(
            @RequestHeader("Authorization") String authorization) {

        return service.getAllPolicies(authorization);
    }

    // Get Policy By ID
    @GetMapping("/{id}")
    public Policy getPolicyById(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {

        return service.getPolicyById(id, authorization);
    }

    // Get Policies By Customer ID
    @GetMapping("/customer/{customerId}")
    public List<Policy> getPoliciesByCustomerId(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long customerId) {

        return service.getPoliciesByCustomerId(customerId, authorization);
    }

    // Update Policy
    @PutMapping("/{id}")
    public Policy updatePolicy(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @Valid @RequestBody Policy policy) {

        return service.updatePolicy(id, policy, authorization);
    }

    // Delete Policy
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePolicy(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {

        service.deletePolicy(id, authorization);
    }
}