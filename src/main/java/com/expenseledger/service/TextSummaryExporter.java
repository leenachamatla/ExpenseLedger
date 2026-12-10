package com.expenseledger.service;

import com.expenseledger.model.Transaction;
import com.expenseledger.model.TransactionType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Exports transactions as a formatted plain-text summary report.
 */
public class TextSummaryExporter implements ReportExporter {
    @Override
    public String export(List<Transaction> transactions) {
        BigDecimal income = transactions.stream()
                .filter(t -> t.getType() == TransactionType.INCOME)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal expense = transactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal net = income.subtract(expense).setScale(2, RoundingMode.HALF_UP);

        StringBuilder sb = new StringBuilder();
        sb.append("=== ExpenseLedger Summary Report ===\n");
        sb.append("Transactions : ").append(transactions.size()).append('\n');
        sb.append("Total Income : ").append(income.toPlainString()).append('\n');
        sb.append("Total Expense: ").append(expense.toPlainString()).append('\n');
        sb.append("Net Balance  : ").append(net.toPlainString()).append('\n');
        sb.append("------------------------------------\n");
        for (Transaction tx : transactions) {
            sb.append(tx).append('\n');
        }
        return sb.toString();
    }
}
