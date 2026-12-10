package com.expenseledger.model;

import com.expenseledger.exception.ValidationException;

/**
 * Direction of cash flow for a transaction.
 */
public enum TransactionType {
    INCOME,
    EXPENSE;

    public static TransactionType fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException("Transaction type cannot be empty.");
        }
        String normalized = value.trim().toUpperCase();
        for (TransactionType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        throw new ValidationException("Unknown transaction type: " + value + " (expected INCOME or EXPENSE)");
    }
}
