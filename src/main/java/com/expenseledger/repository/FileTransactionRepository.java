package com.expenseledger.repository;

import com.expenseledger.exception.StorageException;
import com.expenseledger.model.Category;
import com.expenseledger.model.Transaction;
import com.expenseledger.model.TransactionType;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * Thread-safe NIO.2 CSV-backed implementation of {@link Repository} for transactions.
 * Writes via a temporary file and atomic move to avoid partial writes.
 */
public class FileTransactionRepository implements Repository<Transaction, String> {
    private static final String HEADER = "id,type,category,amount,date,description";

    private final Path storagePath;
    private final Map<String, Transaction> cache = new ConcurrentHashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public FileTransactionRepository(Path storagePath) {
        this.storagePath = storagePath;
        loadFromDisk();
    }

    @Override
    public Transaction save(Transaction entity) {
        lock.writeLock().lock();
        try {
            cache.put(entity.getId(), entity);
            persistToDisk();
            return entity;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<Transaction> findById(String id) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(cache.get(id));
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<Transaction> findAll() {
        lock.readLock().lock();
        try {
            return cache.values().stream()
                    .sorted(Comparator.comparing(Transaction::getDate).reversed()
                            .thenComparing(Transaction::getId))
                    .collect(Collectors.toList());
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public boolean deleteById(String id) {
        lock.writeLock().lock();
        try {
            Transaction removed = cache.remove(id);
            if (removed != null) {
                persistToDisk();
                return true;
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void loadFromDisk() {
        lock.writeLock().lock();
        try {
            if (!Files.exists(storagePath)) {
                return;
            }
            List<String> lines = Files.readAllLines(storagePath, StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.isEmpty() || (i == 0 && HEADER.equals(line))) {
                    continue;
                }
                Transaction tx = parseCsvLine(line);
                cache.put(tx.getId(), tx);
            }
        } catch (IOException e) {
            throw new StorageException("Failed to load transactions from " + storagePath, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void persistToDisk() {
        try {
            Path parent = storagePath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = new ArrayList<>();
            lines.add(HEADER);
            cache.values().stream()
                    .sorted(Comparator.comparing(Transaction::getDate).thenComparing(Transaction::getId))
                    .map(this::toCsvLine)
                    .forEach(lines::add);

            Path tempFile = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
            Files.write(tempFile, lines, StandardCharsets.UTF_8);
            try {
                Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Failed to save transactions to " + storagePath, e);
        }
    }

    private String toCsvLine(Transaction tx) {
        return String.join(",",
                escapeCsv(tx.getId()),
                tx.getType().name(),
                tx.getCategory().name(),
                tx.getAmount().toPlainString(),
                tx.getDate().toString(),
                escapeCsv(tx.getDescription()));
    }

    private Transaction parseCsvLine(String line) {
        List<String> cols = splitCsv(line);
        if (cols.size() != 6) {
            throw new StorageException("Corrupt CSV record: " + line, null);
        }
        return Transaction.builder()
                .id(cols.get(0))
                .type(TransactionType.fromString(cols.get(1)))
                .category(Category.fromString(cols.get(2)))
                .amount(new BigDecimal(cols.get(3)))
                .date(LocalDate.parse(cols.get(4)))
                .description(cols.get(5))
                .build();
    }

    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static List<String> splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else if (ch == '"') {
                inQuotes = true;
            } else if (ch == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
