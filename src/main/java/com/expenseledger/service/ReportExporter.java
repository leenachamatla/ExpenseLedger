package com.expenseledger.service;

import com.expenseledger.model.Transaction;

import java.util.List;

/**
 * Strategy interface for exporting financial ledger reports.
 */
public interface ReportExporter {
    String export(List<Transaction> transactions);
}
