package com.expenseledger.service;

import com.expenseledger.exception.EntityNotFoundException;
import com.expenseledger.model.Budget;
import com.expenseledger.model.Category;
import com.expenseledger.model.Transaction;
import com.expenseledger.model.TransactionType;
import com.expenseledger.repository.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Core domain service handling transaction queries, stream-based aggregations,
 * and monthly category budget monitoring.
 */
public class LedgerService {
    private final Repository<Transaction, String> repository;
    private final Map<String, Budget> budgets = new ConcurrentHashMap<>();

    public LedgerService(Repository<Transaction, String> repository) {
        this.repository = repository;
    }

    public Transaction recordTransaction(Transaction transaction) {
        return repository.save(transaction);
    }

    public Transaction getTransaction(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Transaction not found: " + id));
    }

    public void removeTransaction(String id) {
        if (!repository.deleteById(id)) {
            throw new EntityNotFoundException("Cannot delete missing transaction: " + id);
        }
    }

    public List<Transaction> listAll() {
        return repository.findAll();
    }

    public List<Transaction> filterByMonth(YearMonth month) {
        return repository.findAll().stream()
                .filter(tx -> YearMonth.from(tx.getDate()).equals(month))
                .collect(Collectors.toList());
    }

    public List<Transaction> filterByDateRange(LocalDate startInclusive, LocalDate endInclusive) {
        return repository.findAll().stream()
                .filter(tx -> !tx.getDate().isBefore(startInclusive) && !tx.getDate().isAfter(endInclusive))
                .collect(Collectors.toList());
    }

    public List<Transaction> filterByCategory(Category category) {
        return repository.findAll().stream()
                .filter(tx -> tx.getCategory() == category)
                .collect(Collectors.toList());
    }

    public BigDecimal getTotalByType(TransactionType type) {
        return repository.findAll().stream()
                .filter(tx -> tx.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getNetBalance() {
        return getTotalByType(TransactionType.INCOME)
                .subtract(getTotalByType(TransactionType.EXPENSE))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public Map<Category, BigDecimal> getExpenseBreakdownByCategory(YearMonth month) {
        Map<Category, BigDecimal> breakdown = new EnumMap<>(Category.class);
        filterByMonth(month).stream()
                .filter(tx -> tx.getType() == TransactionType.EXPENSE)
                .forEach(tx -> breakdown.merge(tx.getCategory(), tx.getAmount(), BigDecimal::add));
        return breakdown;
    }

    public void setMonthlyBudget(Budget budget) {
        budgets.put(budgetKey(budget.getCategory(), budget.getMonth()), budget);
    }

    public List<BudgetStatus> evaluateBudgets(YearMonth month) {
        Map<Category, BigDecimal> spentByCategory = getExpenseBreakdownByCategory(month);
        return budgets.values().stream()
                .filter(b -> b.getMonth().equals(month))
                .sorted(Comparator.comparing(b -> b.getCategory().name()))
                .map(b -> {
                    BigDecimal spent = spentByCategory.getOrDefault(b.getCategory(), BigDecimal.ZERO)
                            .setScale(2, RoundingMode.HALF_UP);
                    return new BudgetStatus(b.getCategory(), b.getMonth(), b.getMonthlyLimit(), spent);
                })
                .collect(Collectors.toList());
    }

    private static String budgetKey(Category category, YearMonth month) {
        return category.name() + "@" + month;
    }

    /**
     * Immutable snapshot of budget utilization for a category in a given month.
     */
    public static final class BudgetStatus {
        private final Category category;
        private final YearMonth month;
        private final BigDecimal limit;
        private final BigDecimal spent;

        public BudgetStatus(Category category, YearMonth month, BigDecimal limit, BigDecimal spent) {
            this.category = category;
            this.month = month;
            this.limit = limit;
            this.spent = spent;
        }

        public Category getCategory() {
            return category;
        }

        public YearMonth getMonth() {
            return month;
        }

        public BigDecimal getLimit() {
            return limit;
        }

        public BigDecimal getSpent() {
            return spent;
        }

        public BigDecimal getRemaining() {
            return limit.subtract(spent);
        }

        public boolean isExceeded() {
            return spent.compareTo(limit) > 0;
        }

        public double getUtilizationPercent() {
            if (limit.compareTo(BigDecimal.ZERO) == 0) {
                return 0.0;
            }
            return spent.divide(limit, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .doubleValue();
        }
    }
}
