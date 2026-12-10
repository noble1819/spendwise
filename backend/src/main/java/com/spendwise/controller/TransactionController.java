package com.spendwise.controller;

import com.spendwise.dto.TransactionDtos.ManualTransactionRequest;
import com.spendwise.dto.TransactionDtos.PageResponse;
import com.spendwise.dto.TransactionDtos.ReviewActionRequest;
import com.spendwise.dto.TransactionDtos.SyncBatchRequest;
import com.spendwise.dto.TransactionDtos.SyncBatchResponse;
import com.spendwise.dto.TransactionDtos.TransactionResponse;
import com.spendwise.dto.TransactionDtos.UpdateTransactionRequest;
import com.spendwise.model.TransactionStatus;
import com.spendwise.model.TransactionType;
import com.spendwise.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public PageResponse<TransactionResponse> list(
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return transactionService.search(status, type, categoryId, from, to, q, page, size);
    }

    @PostMapping("/manual")
    public TransactionResponse createManual(@Valid @RequestBody ManualTransactionRequest request) {
        return transactionService.createManual(request);
    }

    @PostMapping("/sync")
    public SyncBatchResponse sync(@Valid @RequestBody SyncBatchRequest request) {
        return transactionService.syncBatch(request);
    }

    @PostMapping("/ingest/notification")
    public TransactionResponse ingestNotification(@RequestBody Map<String, Object> body) {
        return transactionService.ingestNotification(
                asString(body.get("packageName")),
                asString(body.get("title")),
                asString(body.get("text")),
                parseDate(body.get("receivedAt")),
                asString(body.get("deviceId"))
        );
    }

    @PostMapping("/ingest/sms")
    public TransactionResponse ingestSms(@RequestBody Map<String, Object> body) {
        return transactionService.ingestSms(
                asString(body.get("sender")),
                asString(body.get("body")),
                parseDate(body.get("receivedAt")),
                asString(body.get("deviceId"))
        );
    }

    @PostMapping("/{id}/review")
    public TransactionResponse review(@PathVariable Long id, @RequestBody ReviewActionRequest request) {
        return transactionService.review(id, request);
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@PathVariable Long id, @RequestBody UpdateTransactionRequest request) {
        return transactionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        transactionService.delete(id);
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private LocalDateTime parseDate(Object value) {
        if (value == null) {
            return LocalDateTime.now();
        }
        return LocalDateTime.parse(String.valueOf(value));
    }
}
