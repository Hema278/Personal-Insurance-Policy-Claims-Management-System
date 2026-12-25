package com.insurance.payout.exception;

public class PayoutProcessingException extends RuntimeException {

    public PayoutProcessingException(String message) {
        super(message);
    }

    public PayoutProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
