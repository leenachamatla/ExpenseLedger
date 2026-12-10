package com.expenseledger;

import com.expenseledger.exception.LedgerException;
import com.expenseledger.model.Budget;
import com.expenseledger.model.Category;
import com.expenseledger.model.Transaction;
import com.expenseledger.model.TransactionType;
import com.expenseledger.repository.FileTransactionRepository;
import com.expenseledger.service.CsvReportExporter;
import com.expenseledger.service.LedgerService;
import com.expenseledger.service.ReportExporter;
import com.expenseledger.service.TextSummaryExporter;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

/**
 * CLI entry point for ExpenseLedger.
 * Run with "--demo" for an automated non-interactive walkthrough.
 */
public class Main {
    private static final Path DEFAULT_DATA_PATH = Paths.get("data", "ledger.csv");

    public static void main(String[] args) {
        boolean demoMode = Arrays.asList(args).contains("--demo");
        Path dataPath = demoMode ? Paths.get("data", "demo_ledger.csv") : DEFAULT_DATA_PATH;

        LedgerService service = new LedgerService(new FileTransactionRepository(dataPath));

        if (demoMode) {
            runDemo(service);
            return;
        }

        runInteractiveCli(service);
    }

    private static void runDemo(LedgerService service) {
        YearMonth currentMonth = YearMonth.now();
        if (service.listAll().isEmpty()) {
            service.recordTransaction(Transaction.builder()
                    .type(TransactionType.INCOME)
                    .category(Category.SALARY)
                    .amount(new BigDecimal("4200.00"))
                    .date(currentMonth.atDay(1))
                    .description("Monthly Salary")
                    .build());

            service.recordTransaction(Transaction.builder()
                    .type(TransactionType.EXPENSE)
                    .category(Category.FOOD)
                    .amount(new BigDecimal("185.50"))
                    .date(currentMonth.atDay(3))
                    .description("Grocery Market, Weekly")
                    .build());

            service.recordTransaction(Transaction.builder()
                    .type(TransactionType.EXPENSE)
                    .category(Category.FOOD)
                    .amount(new BigDecimal("140.00"))
                    .date(currentMonth.atDay(5))
                    .description("Team Dinner")
                    .build());

            service.recordTransaction(Transaction.builder()
                    .type(TransactionType.EXPENSE)
                    .category(Category.UTILITIES)
                    .amount(new BigDecimal("120.75"))
                    .date(currentMonth.atDay(6))
                    .description("Electricity & Fiber Internet")
                    .build());
        }

        service.setMonthlyBudget(new Budget(Category.FOOD, currentMonth, new BigDecimal("300.00")));
        service.setMonthlyBudget(new Budget(Category.UTILITIES, currentMonth, new BigDecimal("200.00")));

        ReportExporter summaryExporter = new TextSummaryExporter();
        System.out.println(summaryExporter.export(service.listAll()));

        System.out.println("Budget Utilization (" + currentMonth + "):");
        for (LedgerService.BudgetStatus status : service.evaluateBudgets(currentMonth)) {
            String alert = status.isExceeded() ? " [OVER BUDGET]" : " [OK]";
            System.out.printf("  %-13s | Spent: %8s / %8s (%.1f%%)%s%n",
                    status.getCategory(),
                    status.getSpent(),
                    status.getLimit(),
                    status.getUtilizationPercent(),
                    alert);
        }

        Path exportPath = Paths.get("data", "demo_report.csv");
        CompletableFuture<Void> exportTask = CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(exportPath.getParent());
                String csv = new CsvReportExporter().export(service.listAll());
                Files.write(exportPath, csv.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException("Async export failed", e);
            }
        });
        exportTask.join();
        System.out.println("\nAsync CSV report exported to: " + exportPath.toAbsolutePath());
    }

    private static void runInteractiveCli(LedgerService service) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome to ExpenseLedger (Java CLI)");

        while (true) {
            System.out.println("\n1) Add Transaction  2) List All  3) Monthly Breakdown  4) Set Budget  5) Export Report  0) Exit");
            System.out.print("Choose option: ");
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        addTransactionFlow(scanner, service);
                        break;
                    case "2":
                        List<Transaction> all = service.listAll();
                        if (all.isEmpty()) {
                            System.out.println("No transactions recorded yet.");
                        } else {
                            all.forEach(System.out::println);
                        }
                        break;
                    case "3":
                        showMonthlyBreakdown(scanner, service);
                        break;
                    case "4":
                        setBudgetFlow(scanner, service);
                        break;
                    case "5":
                        System.out.println(new TextSummaryExporter().export(service.listAll()));
                        break;
                    case "0":
                        System.out.println("Goodbye!");
                        return;
                    default:
                        System.out.println("Invalid option.");
                }
            } catch (LedgerException | IllegalArgumentException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private static void addTransactionFlow(Scanner scanner, LedgerService service) {
        System.out.print("Type (INCOME/EXPENSE): ");
        TransactionType type = TransactionType.fromString(scanner.nextLine());

        System.out.print("Category (FOOD, TRANSPORT, UTILITIES, ENTERTAINMENT, HEALTH, SALARY, FREELANCE, OTHER): ");
        Category category = Category.fromString(scanner.nextLine());

        System.out.print("Amount: ");
        BigDecimal amount = new BigDecimal(scanner.nextLine().trim());

        System.out.print("Date (YYYY-MM-DD, blank for today): ");
        String dateInput = scanner.nextLine().trim();
        LocalDate date = dateInput.isEmpty() ? LocalDate.now() : LocalDate.parse(dateInput);

        System.out.print("Description: ");
        String description = scanner.nextLine();

        Transaction saved = service.recordTransaction(Transaction.builder()
                .type(type)
                .category(category)
                .amount(amount)
                .date(date)
                .description(description)
                .build());
        System.out.println("Saved: " + saved);
    }

    private static void showMonthlyBreakdown(Scanner scanner, LedgerService service) {
        System.out.print("Month (YYYY-MM, blank for current): ");
        String monthInput = scanner.nextLine().trim();
        YearMonth month = monthInput.isEmpty() ? YearMonth.now() : YearMonth.parse(monthInput);

        Map<Category, BigDecimal> breakdown = service.getExpenseBreakdownByCategory(month);
        System.out.println("Expense Breakdown for " + month + ":");
        if (breakdown.isEmpty()) {
            System.out.println("  (no expenses recorded)");
        } else {
            breakdown.forEach((cat, total) -> System.out.printf("  %-14s : %s%n", cat, total));
        }

        List<LedgerService.BudgetStatus> statuses = service.evaluateBudgets(month);
        if (!statuses.isEmpty()) {
            System.out.println("Budgets:");
            statuses.forEach(s -> System.out.printf("  %-14s : %s / %s (%.1f%%)%s%n",
                    s.getCategory(), s.getSpent(), s.getLimit(), s.getUtilizationPercent(),
                    s.isExceeded() ? " [OVER BUDGET]" : ""));
        }
    }

    private static void setBudgetFlow(Scanner scanner, LedgerService service) {
        System.out.print("Category: ");
        Category category = Category.fromString(scanner.nextLine());

        System.out.print("Month (YYYY-MM, blank for current): ");
        String monthInput = scanner.nextLine().trim();
        YearMonth month = monthInput.isEmpty() ? YearMonth.now() : YearMonth.parse(monthInput);

        System.out.print("Monthly Limit: ");
        BigDecimal limit = new BigDecimal(scanner.nextLine().trim());

        service.setMonthlyBudget(new Budget(category, month, limit));
        System.out.println("Budget set for " + category + " (" + month + "): " + limit);
    }
}
