package com.insurance.payout.service;

import java.util.List;

import com.insurance.payout.dto.PayoutRequestDTO;
import com.insurance.payout.dto.PayoutResponseDTO;
import com.insurance.payout.dto.PayoutStatusDTO;

public interface PayoutService {

    PayoutResponseDTO createPayout(PayoutRequestDTO request);

    PayoutResponseDTO getPayoutById(Long id);

    PayoutResponseDTO getPayoutByReference(String payoutReference);

    List<PayoutResponseDTO> getPayoutsByClaimId(Long claimId);

    PayoutStatusDTO getPayoutStatus(Long id);
}
