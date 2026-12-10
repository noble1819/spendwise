package com.spendwise.service;

import com.spendwise.model.Transaction;
import com.spendwise.model.TransactionStatus;
import com.spendwise.repository.TransactionRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExportService {

    private final TransactionRepository transactionRepository;

    public ExportService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(String monthKey) {
        List<Transaction> txns = loadMonth(monthKey);
        String header = "id,amount,type,source,status,merchant,upiApp,category,occurredAt,referenceId,note\n";
        String body = txns.stream().map(this::toCsvRow).collect(Collectors.joining());
        return (header + body).getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] exportExcel(String monthKey) {
        List<Transaction> txns = loadMonth(monthKey);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Transactions");
            Row header = sheet.createRow(0);
            String[] cols = {
                    "ID", "Amount", "Type", "Source", "Status", "Merchant", "UPI App",
                    "Category", "Occurred At", "Reference", "Note"
            };
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }

            int rowIdx = 1;
            for (Transaction txn : txns) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(txn.getId());
                row.createCell(1).setCellValue(txn.getAmount().doubleValue());
                row.createCell(2).setCellValue(txn.getType().name());
                row.createCell(3).setCellValue(txn.getSource().name());
                row.createCell(4).setCellValue(txn.getStatus().name());
                row.createCell(5).setCellValue(nullSafe(txn.getMerchant()));
                row.createCell(6).setCellValue(nullSafe(txn.getUpiApp()));
                row.createCell(7).setCellValue(txn.getCategory() == null ? "" : txn.getCategory().getName());
                row.createCell(8).setCellValue(txn.getOccurredAt().toString());
                row.createCell(9).setCellValue(nullSafe(txn.getReferenceId()));
                row.createCell(10).setCellValue(nullSafe(txn.getNote()));
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to export Excel", e);
        }
    }

    private List<Transaction> loadMonth(String monthKey) {
        YearMonth month = monthKey == null || monthKey.isBlank() ? YearMonth.now() : YearMonth.parse(monthKey);
        LocalDateTime from = month.atDay(1).atStartOfDay();
        LocalDateTime to = month.plusMonths(1).atDay(1).atStartOfDay();
        return transactionRepository
                .findByOccurredAtGreaterThanEqualAndOccurredAtLessThanAndStatusOrderByOccurredAtDesc(
                        from, to, TransactionStatus.CONFIRMED
                );
    }

    private String toCsvRow(Transaction txn) {
        return String.join(",",
                String.valueOf(txn.getId()),
                txn.getAmount().toPlainString(),
                txn.getType().name(),
                txn.getSource().name(),
                txn.getStatus().name(),
                csv(txn.getMerchant()),
                csv(txn.getUpiApp()),
                csv(txn.getCategory() == null ? "" : txn.getCategory().getName()),
                csv(txn.getOccurredAt().toString()),
                csv(txn.getReferenceId()),
                csv(txn.getNote())
        ) + "\n";
    }

    private String csv(String value) {
        String v = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + v + "\"";
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
