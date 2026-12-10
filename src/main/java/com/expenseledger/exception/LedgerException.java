package com.expenseledger.exception;

/**
 * Base runtime exception for all ExpenseLedger domain and infrastructure failures.
 */
public class LedgerException extends RuntimeException {
    public LedgerException(String message) {
        super(message);
    }

    public LedgerException(String message, Throwable cause) {
        super(message, cause);
    }
}
