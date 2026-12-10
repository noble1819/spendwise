package com.spendwise.service;

import com.spendwise.dto.TransactionDtos.CategoryRef;
import com.spendwise.dto.TransactionDtos.TransactionResponse;
import com.spendwise.model.Category;
import com.spendwise.model.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionResponse toResponse(Transaction txn) {
        return new TransactionResponse(
                txn.getId(),
                txn.getAmount(),
                txn.getType(),
                txn.getSource(),
                txn.getStatus(),
                txn.getMerchant(),
                txn.getUpiApp(),
                txn.getReferenceId(),
                txn.getAccountHint(),
                toCategoryRef(txn.getCategory()),
                txn.getOccurredAt(),
                txn.getNote(),
                txn.getFingerprint(),
                txn.getDeviceId(),
                txn.getSynced(),
                txn.getCreatedAt(),
                txn.getUpdatedAt()
        );
    }

    private CategoryRef toCategoryRef(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryRef(category.getId(), category.getName(), category.getColor(), category.getIcon());
    }
}
