package com.expenseledger.model;

import com.expenseledger.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable representation of an income or expense entry.
 * Uses the Builder pattern to enforce domain validation at construction time.
 */
public final class Transaction {
    private final String id;
    private final TransactionType type;
    private final Category category;
    private final BigDecimal amount;
    private final LocalDate date;
    private final String description;

    private Transaction(Builder builder) {
        this.id = builder.id;
        this.type = builder.type;
        this.category = builder.category;
        this.amount = builder.amount;
        this.date = builder.date;
        this.description = builder.description;
    }

    public String getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public Category getCategory() {
        return category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDescription() {
        return description;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction)) return false;
        Transaction that = (Transaction) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | %-7s | %-13s | %10s | %s",
                id.substring(0, Math.min(8, id.length())),
                date,
                type,
                category,
                amount.toPlainString(),
                description);
    }

    public static final class Builder {
        private String id;
        private TransactionType type;
        private Category category;
        private BigDecimal amount;
        private LocalDate date = LocalDate.now();
        private String description = "";

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder type(TransactionType type) {
            this.type = type;
            return this;
        }

        public Builder category(Category category) {
            this.category = category;
            return this;
        }

        public Builder amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        public Builder amount(double amount) {
            this.amount = BigDecimal.valueOf(amount);
            return this;
        }

        public Builder date(LocalDate date) {
            this.date = date;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Transaction build() {
            if (id == null || id.trim().isEmpty()) {
                id = UUID.randomUUID().toString();
            } else {
                id = id.trim();
            }
            if (type == null) {
                throw new ValidationException("Transaction type is required.");
            }
            if (category == null) {
                throw new ValidationException("Category is required.");
            }
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ValidationException("Amount must be greater than zero.");
            }
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            if (date == null) {
                throw new ValidationException("Transaction date is required.");
            }
            if (description == null || description.trim().isEmpty()) {
                throw new ValidationException("Description cannot be empty.");
            }
            description = description.trim();
            return new Transaction(this);
        }
    }
}
