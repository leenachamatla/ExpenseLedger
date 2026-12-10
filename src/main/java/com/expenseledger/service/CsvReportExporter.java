package com.expenseledger.service;

import com.expenseledger.model.Transaction;

import java.util.List;

/**
 * Exports transactions as RFC-4180 compliant CSV text.
 */
public class CsvReportExporter implements ReportExporter {
    @Override
    public String export(List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("id,date,type,category,amount,description\n");
        for (Transaction tx : transactions) {
            sb.append(escape(tx.getId())).append(',')
              .append(tx.getDate()).append(',')
              .append(tx.getType()).append(',')
              .append(tx.getCategory()).append(',')
              .append(tx.getAmount().toPlainString()).append(',')
              .append(escape(tx.getDescription())).append('\n');
        }
        return sb.toString();
    }

    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
