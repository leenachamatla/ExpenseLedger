package com.expenseledger.model;

import com.expenseledger.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

/**
 * Monthly spending cap for a specific expense category.
 */
public final class Budget {
    private final Category category;
    private final YearMonth month;
    private final BigDecimal monthlyLimit;

    public Budget(Category category, YearMonth month, BigDecimal monthlyLimit) {
        if (category == null) {
            throw new ValidationException("Budget category is required.");
        }
        if (month == null) {
            throw new ValidationException("Budget month is required.");
        }
        if (monthlyLimit == null || monthlyLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Monthly limit must be positive.");
        }
        this.category = category;
        this.month = month;
        this.monthlyLimit = monthlyLimit.setScale(2, RoundingMode.HALF_UP);
    }

    public Category getCategory() {
        return category;
    }

    public YearMonth getMonth() {
        return month;
    }

    public BigDecimal getMonthlyLimit() {
        return monthlyLimit;
    }
}
