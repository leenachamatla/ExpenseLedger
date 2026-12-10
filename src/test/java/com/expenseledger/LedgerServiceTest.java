package com.expenseledger;

import com.expenseledger.exception.EntityNotFoundException;
import com.expenseledger.exception.ValidationException;
import com.expenseledger.model.Budget;
import com.expenseledger.model.Category;
import com.expenseledger.model.Transaction;
import com.expenseledger.model.TransactionType;
import com.expenseledger.repository.FileTransactionRepository;
import com.expenseledger.service.CsvReportExporter;
import com.expenseledger.service.LedgerService;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Self-contained unit test suite (requires zero external dependencies).
 * Run with: java -cp out com.expenseledger.LedgerServiceTest
 */
public class LedgerServiceTest {
    public static void main(String[] args) throws Exception {
        testValidationRejectsInvalidTransaction();
        testCrudAndFilePersistenceRoundTrip();
        testStreamAggregationsAndBudgetAlerts();
        testCsvReportExporterEscaping();
        System.out.println("ALL TESTS PASSED (4/4)");
    }

    private static void testValidationRejectsInvalidTransaction() {
        boolean failedOnNegativeAmount = false;
        try {
            Transaction.builder()
                    .type(TransactionType.EXPENSE)
                    .category(Category.FOOD)
                    .amount(-10.0)
                    .description("Invalid")
                    .build();
        } catch (ValidationException expected) {
            failedOnNegativeAmount = true;
        }
        assertTrue(failedOnNegativeAmount, "Negative amount must throw ValidationException");

        boolean failedOnEmptyDescription = false;
        try {
            Transaction.builder()
                    .type(TransactionType.INCOME)
                    .category(Category.SALARY)
                    .amount(100.0)
                    .description("   ")
                    .build();
        } catch (ValidationException expected) {
            failedOnEmptyDescription = true;
        }
        assertTrue(failedOnEmptyDescription, "Blank description must throw ValidationException");
    }

    private static void testCrudAndFilePersistenceRoundTrip() throws Exception {
        Path tempDir = Files.createTempDirectory("expense-ledger-test");
        Path csvFile = tempDir.resolve("ledger.csv");

        FileTransactionRepository repo1 = new FileTransactionRepository(csvFile);
        LedgerService service1 = new LedgerService(repo1);

        Transaction saved = service1.recordTransaction(Transaction.builder()
                .type(TransactionType.EXPENSE)
                .category(Category.TRANSPORT)
                .amount(new BigDecimal("24.50"))
                .date(LocalDate.of(2026, 12, 5))
                .description("Train ticket, Zone 1")
                .build());

        // Reload from disk in a fresh repository instance
        FileTransactionRepository repo2 = new FileTransactionRepository(csvFile);
        LedgerService service2 = new LedgerService(repo2);
        Transaction reloaded = service2.getTransaction(saved.getId());

        assertEquals(new BigDecimal("24.50"), reloaded.getAmount(), "Persisted amount mismatch");
        assertEquals("Train ticket, Zone 1", reloaded.getDescription(), "Comma-escaped description mismatch");

        service2.removeTransaction(saved.getId());
        boolean missingAfterDelete = false;
        try {
            service2.getTransaction(saved.getId());
        } catch (EntityNotFoundException expected) {
            missingAfterDelete = true;
        }
        assertTrue(missingAfterDelete, "Deleted transaction should throw EntityNotFoundException");
    }

    private static void testStreamAggregationsAndBudgetAlerts() throws Exception {
        Path tempDir = Files.createTempDirectory("expense-ledger-agg");
        LedgerService service = new LedgerService(new FileTransactionRepository(tempDir.resolve("agg.csv")));
        YearMonth ym = YearMonth.of(2026, 12);

        service.recordTransaction(Transaction.builder()
                .type(TransactionType.INCOME)
                .category(Category.SALARY)
                .amount(new BigDecimal("3000.00"))
                .date(ym.atDay(1))
                .description("Paycheck")
                .build());

        service.recordTransaction(Transaction.builder()
                .type(TransactionType.EXPENSE)
                .category(Category.FOOD)
                .amount(new BigDecimal("180.00"))
                .date(ym.atDay(2))
                .description("Groceries")
                .build());

        service.recordTransaction(Transaction.builder()
                .type(TransactionType.EXPENSE)
                .category(Category.FOOD)
                .amount(new BigDecimal("70.00"))
                .date(ym.atDay(4))
                .description("Restaurant")
                .build());

        assertEquals(new BigDecimal("3000.00"), service.getTotalByType(TransactionType.INCOME), "Income total mismatch");
        assertEquals(new BigDecimal("250.00"), service.getTotalByType(TransactionType.EXPENSE), "Expense total mismatch");
        assertEquals(new BigDecimal("2750.00"), service.getNetBalance(), "Net balance mismatch");

        Map<Category, BigDecimal> breakdown = service.getExpenseBreakdownByCategory(ym);
        assertEquals(new BigDecimal("250.00"), breakdown.get(Category.FOOD), "Category breakdown mismatch");

        service.setMonthlyBudget(new Budget(Category.FOOD, ym, new BigDecimal("200.00")));
        List<LedgerService.BudgetStatus> statuses = service.evaluateBudgets(ym);
        assertEquals(1, statuses.size(), "Expected 1 budget status");
        assertTrue(statuses.get(0).isExceeded(), "FOOD budget should be marked exceeded");
    }

    private static void testCsvReportExporterEscaping() {
        Transaction tx = Transaction.builder()
                .id("tx-1")
                .type(TransactionType.EXPENSE)
                .category(Category.OTHER)
                .amount(new BigDecimal("19.99"))
                .date(LocalDate.of(2026, 12, 10))
                .description("Coffee, \"Special\" Roast")
                .build();

        String csv = new CsvReportExporter().export(List.of(tx));
        assertTrue(csv.contains("\"Coffee, \"\"Special\"\" Roast\""), "CSV quotes must be properly escaped");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " | expected=" + expected + ", actual=" + actual);
        }
    }
}
