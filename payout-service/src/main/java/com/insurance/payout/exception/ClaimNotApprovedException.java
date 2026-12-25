package com.insurance.payout.exception;

public class ClaimNotApprovedException extends RuntimeException {

    public ClaimNotApprovedException(String message) {
        super(message);
    }
}
