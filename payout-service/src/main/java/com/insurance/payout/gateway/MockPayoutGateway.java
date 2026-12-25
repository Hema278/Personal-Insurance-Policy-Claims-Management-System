package com.insurance.payout.gateway;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

@Component
public class MockPayoutGateway implements PayoutGateway {

    @Override
    public GatewayResult processPayout(
            String payoutReference,
            BigDecimal amount,
            String currency,
            String paymentMethod,
            String destinationReference) {

        if (amount == null || amount.signum() <= 0) {
            return new GatewayResult(false, null, "Invalid payout amount");
        }

        String txRef = "TX-" + payoutReference + "-" + LocalDateTime.now().toLocalTime().toSecondOfDay();
        return new GatewayResult(true, txRef, null);
    }
}
