package com.insurance.customer.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.customer.entity.Customer;

public interface CustomerRepository
        extends JpaRepository<Customer, Long> {

}
