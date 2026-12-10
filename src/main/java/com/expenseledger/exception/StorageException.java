package com.expenseledger.exception;

public class StorageException extends LedgerException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
