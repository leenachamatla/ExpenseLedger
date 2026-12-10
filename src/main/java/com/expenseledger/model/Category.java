package com.expenseledger.model;

import com.expenseledger.exception.ValidationException;

/**
 * Supported financial transaction categories.
 */
public enum Category {
    FOOD("Food & Dining"),
    TRANSPORT("Transport"),
    UTILITIES("Utilities & Bills"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health & Medical"),
    SALARY("Salary"),
    FREELANCE("Freelance"),
    OTHER("Other");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a category name case-insensitively.
     */
    public static Category fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException("Category cannot be empty.");
        }
        String normalized = value.trim().toUpperCase();
        for (Category category : values()) {
            if (category.name().equals(normalized)) {
                return category;
            }
        }
        throw new ValidationException("Unknown category: " + value);
    }
}
