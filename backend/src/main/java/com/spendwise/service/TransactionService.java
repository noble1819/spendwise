package com.spendwise.service;

import com.spendwise.dto.TransactionDtos.IngestTransactionRequest;
import com.spendwise.dto.TransactionDtos.ManualTransactionRequest;
import com.spendwise.dto.TransactionDtos.PageResponse;
import com.spendwise.dto.TransactionDtos.ReviewActionRequest;
import com.spendwise.dto.TransactionDtos.SyncBatchRequest;
import com.spendwise.dto.TransactionDtos.SyncBatchResponse;
import com.spendwise.dto.TransactionDtos.TransactionResponse;
import com.spendwise.dto.TransactionDtos.UpdateTransactionRequest;
import com.spendwise.model.Category;
import com.spendwise.model.Transaction;
import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionStatus;
import com.spendwise.model.TransactionType;
import com.spendwise.parser.ParsedTransaction;
import com.spendwise.parser.SmsParser;
import com.spendwise.parser.UpiNotificationParser;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final CategorizationService categorizationService;
    private final FingerprintService fingerprintService;
    private final TransactionMapper mapper;
    private final SmsParser smsParser;
    private final UpiNotificationParser upiNotificationParser;

    public TransactionService(
            TransactionRepository transactionRepository,
            CategoryRepository categoryRepository,
            CategorizationService categorizationService,
            FingerprintService fingerprintService,
            TransactionMapper mapper,
            SmsParser smsParser,
            UpiNotificationParser upiNotificationParser
    ) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.categorizationService = categorizationService;
        this.fingerprintService = fingerprintService;
        this.mapper = mapper;
        this.smsParser = smsParser;
        this.upiNotificationParser = upiNotificationParser;
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> search(
            TransactionStatus status,
            TransactionType type,
            Long categoryId,
            LocalDateTime from,
            LocalDateTime to,
            String q,
            int page,
            int size
    ) {
        Page<Transaction> result = transactionRepository.search(
                status,
                type,
                categoryId,
                from,
                to,
                q,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt"))
        );
        return new PageResponse<>(
                result.getContent().stream().map(mapper::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional
    public TransactionResponse createManual(ManualTransactionRequest request) {
        Transaction txn = new Transaction();
        txn.setAmount(request.amount());
        txn.setType(request.type());
        txn.setSource(TransactionSource.MANUAL);
        txn.setStatus(TransactionStatus.CONFIRMED);
        txn.setMerchant(blankToNull(request.merchant()));
        txn.setOccurredAt(request.occurredAt() != null ? request.occurredAt() : LocalDateTime.now());
        txn.setNote(blankToNull(request.note()));
        txn.setDeviceId("web");
        txn.setSynced(true);

        if (request.categoryId() != null) {
            txn.setCategory(requireCategory(request.categoryId()));
        } else {
            categorizationService.categorize(
                    txn.getMerchant(),
                    txn.getNote(),
                    null,
                    txn.getType() == TransactionType.CREDIT
            ).ifPresent(txn::setCategory);
        }

        txn.setFingerprint(fingerprintService.build(
                txn.getAmount(),
                txn.getType(),
                txn.getSource(),
                txn.getMerchant(),
                "MANUAL-" + UUID.randomUUID(),
                txn.getOccurredAt(),
                txn.getNote()
        ));

        return mapper.toResponse(transactionRepository.save(txn));
    }

    @Transactional
    public SyncBatchResponse syncBatch(SyncBatchRequest request) {
        int accepted = 0;
        int duplicates = 0;
        int needsReview = 0;
        List<TransactionResponse> created = new ArrayList<>();

        for (IngestTransactionRequest item : request.transactions()) {
            IngestResult result = ingest(item, request.deviceId());
            switch (result.outcome()) {
                case CREATED -> {
                    accepted++;
                    created.add(result.response());
                    if (result.response().status() == TransactionStatus.NEEDS_REVIEW) {
                        needsReview++;
                    }
                }
                case DUPLICATE -> duplicates++;
            }
        }

        return new SyncBatchResponse(accepted, duplicates, needsReview, created);
    }

    @Transactional
    public TransactionResponse ingestNotification(String packageName, String title, String text, LocalDateTime receivedAt, String deviceId) {
        ParsedTransaction parsed = upiNotificationParser
                .parse(packageName, title, text, receivedAt)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to parse notification"));

        return ingestParsed(parsed, deviceId == null ? "android" : deviceId).response();
    }

    @Transactional
    public TransactionResponse ingestSms(String sender, String body, LocalDateTime receivedAt, String deviceId) {
        ParsedTransaction parsed = smsParser
                .parse(sender, body, receivedAt)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to parse SMS"));

        return ingestParsed(parsed, deviceId == null ? "android" : deviceId).response();
    }

    @Transactional
    public TransactionResponse review(Long id, ReviewActionRequest request) {
        Transaction txn = requireTransaction(id);
        if (request.ignore()) {
            txn.setStatus(TransactionStatus.IGNORED);
            return mapper.toResponse(transactionRepository.save(txn));
        }

        if (request.merchant() != null && !request.merchant().isBlank()) {
            txn.setMerchant(request.merchant().trim());
        }
        if (request.note() != null) {
            txn.setNote(blankToNull(request.note()));
        }
        if (request.categoryId() != null) {
            txn.setCategory(requireCategory(request.categoryId()));
        } else if (txn.getCategory() == null) {
            categorizationService.categorize(
                    txn.getMerchant(),
                    txn.getNote(),
                    txn.getUpiApp(),
                    txn.getType() == TransactionType.CREDIT
            ).ifPresent(txn::setCategory);
        }

        if (txn.getAmount() == null || txn.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be set before confirming");
        }

        txn.setStatus(TransactionStatus.CONFIRMED);
        return mapper.toResponse(transactionRepository.save(txn));
    }

    @Transactional
    public TransactionResponse update(Long id, UpdateTransactionRequest request) {
        Transaction txn = requireTransaction(id);
        if (request.merchant() != null) {
            txn.setMerchant(blankToNull(request.merchant()));
        }
        if (request.note() != null) {
            txn.setNote(blankToNull(request.note()));
        }
        if (request.categoryId() != null) {
            txn.setCategory(requireCategory(request.categoryId()));
        }
        if (request.status() != null) {
            txn.setStatus(request.status());
        }
        return mapper.toResponse(transactionRepository.save(txn));
    }

    @Transactional
    public void delete(Long id) {
        if (!transactionRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found");
        }
        transactionRepository.deleteById(id);
    }

    private IngestResult ingest(IngestTransactionRequest item, String deviceId) {
        String fingerprint = item.fingerprint();
        if (fingerprint == null || fingerprint.isBlank()) {
            fingerprint = fingerprintService.build(
                    item.amount(),
                    item.type(),
                    item.source(),
                    item.merchant(),
                    item.referenceId(),
                    item.occurredAt(),
                    item.rawPayload()
            );
        }

        if (transactionRepository.existsByFingerprint(fingerprint)) {
            return new IngestResult(IngestOutcome.DUPLICATE, null);
        }

        Transaction txn = new Transaction();
        txn.setAmount(item.amount());
        txn.setType(item.type());
        txn.setSource(item.source());
        txn.setMerchant(blankToNull(item.merchant()));
        txn.setUpiApp(blankToNull(item.upiApp()));
        txn.setReferenceId(blankToNull(item.referenceId()));
        txn.setAccountHint(blankToNull(item.accountHint()));
        txn.setOccurredAt(item.occurredAt() != null ? item.occurredAt() : LocalDateTime.now());
        txn.setNote(blankToNull(item.note()));
        txn.setRawPayload(blankToNull(item.rawPayload()));
        txn.setFingerprint(fingerprint);
        txn.setDeviceId(deviceId == null ? "android" : deviceId);
        txn.setSynced(true);

        boolean needsReview = Boolean.TRUE.equals(item.needsReview())
                || txn.getMerchant() == null
                || txn.getAmount().compareTo(BigDecimal.ZERO) <= 0;
        txn.setStatus(needsReview ? TransactionStatus.NEEDS_REVIEW : TransactionStatus.CONFIRMED);

        if (!needsReview) {
            categorizationService.categorize(
                    txn.getMerchant(),
                    txn.getNote(),
                    txn.getUpiApp(),
                    txn.getType() == TransactionType.CREDIT
            ).ifPresent(txn::setCategory);
        }

        Transaction saved = transactionRepository.save(txn);
        return new IngestResult(IngestOutcome.CREATED, mapper.toResponse(saved));
    }

    private IngestResult ingestParsed(ParsedTransaction parsed, String deviceId) {
        IngestTransactionRequest request = new IngestTransactionRequest(
                parsed.amount().compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.valueOf(0.01) : parsed.amount(),
                parsed.type(),
                parsed.source(),
                parsed.merchant(),
                parsed.upiApp(),
                parsed.referenceId(),
                parsed.accountHint(),
                parsed.occurredAt(),
                null,
                parsed.rawPayload(),
                null,
                deviceId,
                parsed.needsReview() || parsed.amount().compareTo(BigDecimal.ZERO) <= 0
        );
        if (parsed.amount().compareTo(BigDecimal.ZERO) <= 0) {
            // Keep zero-ish placeholder but force review
            request = new IngestTransactionRequest(
                    BigDecimal.valueOf(0.01),
                    parsed.type(),
                    parsed.source(),
                    parsed.merchant(),
                    parsed.upiApp(),
                    parsed.referenceId(),
                    parsed.accountHint(),
                    parsed.occurredAt(),
                    "Unparsed amount — please correct",
                    parsed.rawPayload(),
                    null,
                    deviceId,
                    true
            );
        }
        return ingest(request, deviceId);
    }

    private Transaction requireTransaction(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    private Category requireCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category not found"));
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private enum IngestOutcome {
        CREATED,
        DUPLICATE
    }

    private record IngestResult(IngestOutcome outcome, TransactionResponse response) {
    }
}
