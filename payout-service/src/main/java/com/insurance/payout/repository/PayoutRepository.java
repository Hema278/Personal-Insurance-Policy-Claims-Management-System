package com.insurance.payout.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.payout.entity.Payout;
import com.insurance.payout.entity.PayoutStatus;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    Optional<Payout> findByPayoutReference(String payoutReference);

    List<Payout> findByClaimId(Long claimId);

    boolean existsByClaimIdAndPayoutStatusIn(Long claimId, List<PayoutStatus> statuses);
}
