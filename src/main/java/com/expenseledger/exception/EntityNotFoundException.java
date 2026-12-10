package com.expenseledger.exception;

public class EntityNotFoundException extends LedgerException {
    public EntityNotFoundException(String message) {
        super(message);
    }
}
