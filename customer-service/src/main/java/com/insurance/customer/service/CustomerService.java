package com.insurance.customer.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.insurance.customer.dto.CustomerUpdateRequest;
import com.insurance.customer.entity.Customer;
import com.insurance.customer.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

@Service
public class CustomerService {

    private final CustomerRepository repository;
    private final PasswordEncoder passwordEncoder;


    public CustomerService(
            CustomerRepository repository,
            PasswordEncoder passwordEncoder) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    // Register customer
    public Customer registerCustomer(Customer customer) {
    	
    	String hashedPassword =
                passwordEncoder.encode(customer.getPassword());

        customer.setPassword(hashedPassword);
        return repository.save(customer);
    }

    // Get all customers
    public List<Customer> getAllCustomers() {

        return repository.findAll();
    }

    // Get customer by ID
    public Customer getCustomerById(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                    new RuntimeException("Customer not found"));
    }
    
    @Transactional
    public Customer updateMyProfile(
            Long customerId,
            CustomerUpdateRequest request) {

        Customer customer = repository.findById(customerId)
                .orElseThrow(() ->
                    new RuntimeException("Customer not found"));

        if (request.getName() != null) {
            customer.setName(request.getName());
        }

        if (request.getPhone() != null) {
            customer.setPhone(request.getPhone());
        }

        if (request.getAddress() != null) {
            customer.setAddress(request.getAddress());
        }

        return repository.save(customer);
    }

    // Delete customer
    public void deleteCustomer(Long id) {

        Customer customer = getCustomerById(id);

        repository.delete(customer);
    }

	
}