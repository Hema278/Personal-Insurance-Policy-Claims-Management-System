package com.insurance.payout.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.payout.entity.PayoutTransaction;

public interface PayoutTransactionRepository extends JpaRepository<PayoutTransaction, Long> {

    List<PayoutTransaction> findByPayoutId(Long payoutId);
}
