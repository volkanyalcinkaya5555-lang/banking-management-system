package com.aldervale.banking.exception;

/** The request is well formed, but a banking rule does not allow it. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
