package com.insurance.customer.controller;

import java.security.Principal;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.insurance.customer.entity.Customer;
import com.insurance.customer.service.CustomerService;
import com.insurance.customer.dto.CustomerUpdateRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    // 1. Register customer
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Customer registerCustomer(
            @Valid @RequestBody Customer request) {

        return service.registerCustomer(request);
    }

 // 2. Get logged-in customer's profile
    @GetMapping("/me")
    public Customer getMyProfile(Principal principal) {

        Long customerId = Long.valueOf(principal.getName());

        return service.getCustomerById(customerId);
    }

    // 3. Update logged-in customer's profile
    @PatchMapping("/me")
    public Customer updateMyProfile(
            Principal principal,
            @Valid @RequestBody CustomerUpdateRequest request) {

        Long customerId = Long.valueOf(principal.getName());

        return service.updateMyProfile(customerId, request);
    }

    // 4. Get customer by ID (used by trusted internal services)
    @GetMapping("/{id}")
    public Customer getCustomerById(
            @PathVariable Long id,
            Authentication authentication) {

        Set<String> authorities = authentication.getAuthorities()
                .stream()
                .map(a -> a.getAuthority())
                .collect(java.util.stream.Collectors.toSet());

        boolean isStaff = authorities.contains("ROLE_ADMIN")
                || authorities.contains("ROLE_AGENT");
        boolean isCustomer = authorities.contains("ROLE_CUSTOMER");

        if (isStaff) {
            return service.getCustomerById(id);
        }

        if (isCustomer && String.valueOf(id).equals(authentication.getName())) {
            return service.getCustomerById(id);
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }
}



/*
package com.insurance.customer.controller;


import java.util.List;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import jakarta.validation.Valid;

import com.insurance.customer.entity.Customer;
import com.insurance.customer.service.CustomerService;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    // Create customer
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Customer registerCustomer(
            @Valid @RequestBody Customer customer) {

        return service.registerCustomer(customer);
    }

    // Get all customers
    @GetMapping
    public List<Customer> getAllCustomers() {

        return service.getAllCustomers();
    }

    // Get customer by ID
    @GetMapping("/{id}")
    public Customer getCustomerById(@PathVariable Long id) {

        return service.getCustomerById(id);
    }

    // Update customer
    @PutMapping("/{id}")
    public Customer updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody Customer customer) {

        return service.updateCustomer(id, customer);
    }

    // Delete customer
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomer(@PathVariable Long id) {

        service.deleteCustomer(id);
    }
}

*/