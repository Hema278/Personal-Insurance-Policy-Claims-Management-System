package com.insurance.payout.gateway;

import java.math.BigDecimal;

public interface PayoutGateway {

    GatewayResult processPayout(
            String payoutReference,
            BigDecimal amount,
            String currency,
            String paymentMethod,
            String destinationReference);

    record GatewayResult(boolean success, String transactionReference, String failureReason) {
    }
}
