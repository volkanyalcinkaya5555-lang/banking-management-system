package com.aldervale.banking.exception;

public class InsufficientFundsException extends BusinessRuleException {

    public InsufficientFundsException() {
        super("Insufficient funds for this transaction");
    }
}
