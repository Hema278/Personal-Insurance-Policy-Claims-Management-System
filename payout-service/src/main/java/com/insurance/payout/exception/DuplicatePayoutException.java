package com.insurance.payout.exception;

public class DuplicatePayoutException extends RuntimeException {

    public DuplicatePayoutException(String message) {
        super(message);
    }
}
