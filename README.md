# ExpenseLedger (Intermediate Java Project)

A clean, zero-dependency **Personal Finance & Budget Ledger** built in Java 11+.

## Intermediate Java Concepts Demonstrated
- **Layered Architecture**: `model`, `exception`, `repository`, `service`, and CLI `Main`.
- **Design Patterns**:
  - **Builder Pattern** (`Transaction.Builder`) with domain validation.
  - **Repository Pattern** (`Repository<T, ID>` generic interface + `FileTransactionRepository`).
  - **Strategy Pattern** (`ReportExporter` with `CsvReportExporter` & `TextSummaryExporter`).
- **Financial Precision**: `java.math.BigDecimal` with `RoundingMode.HALF_UP`.
- **Thread-Safe NIO.2 Persistence**: `ConcurrentHashMap`, `ReentrantReadWriteLock`, RFC-4180 CSV escaping, and atomic temp-file writes (`Files.move`).
- **Java Streams & Time API**: `YearMonth`, `LocalDate`, `Collectors`, `EnumMap`, and `CompletableFuture` async report export.
- **Custom Exception Hierarchy**: `LedgerException`, `ValidationException`, `EntityNotFoundException`, `StorageException`.

## Project Structure
```text
ExpenseLedger/
├── pom.xml
├── src/
│   ├── main/java/com/expenseledger/
│   │   ├── Main.java
│   │   ├── exception/
│   │   │   ├── EntityNotFoundException.java
│   │   │   ├── LedgerException.java
│   │   │   ├── StorageException.java
│   │   │   └── ValidationException.java
│   │   ├── model/
│   │   │   ├── Budget.java
│   │   │   ├── Category.java
│   │   │   ├── Transaction.java
│   │   │   └── TransactionType.java
│   │   ├── repository/
│   │   │   ├── FileTransactionRepository.java
│   │   │   └── Repository.java
│   │   └── service/
│   │       ├── CsvReportExporter.java
│   │       ├── LedgerService.java
│   │       ├── ReportExporter.java
│   │       └── TextSummaryExporter.java
│   └── test/java/com/expenseledger/
│       └── LedgerServiceTest.java
```

## Quick Start (Pure JDK, No External Tools Required)

From inside `ExpenseLedger/`:

### 1. Compile main + test sources (PowerShell)
```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }
javac -d out $files
```

### 2. Run unit tests
```powershell
java -cp out com.expenseledger.LedgerServiceTest
```

### 3. Run automated demo
```powershell
java -cp out com.expenseledger.Main --demo
```

### 4. Run interactive CLI
```powershell
java -cp out com.expenseledger.Main
```
