package com.spendwise.repository;

import com.spendwise.model.Transaction;
import com.spendwise.model.TransactionStatus;
import com.spendwise.model.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByFingerprint(String fingerprint);

    boolean existsByFingerprint(String fingerprint);

    Page<Transaction> findByStatus(TransactionStatus status, Pageable pageable);

    @Query("""
            SELECT t FROM Transaction t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:type IS NULL OR t.type = :type)
              AND (:categoryId IS NULL OR t.category.id = :categoryId)
              AND (:from IS NULL OR t.occurredAt >= :from)
              AND (:to IS NULL OR t.occurredAt <= :to)
              AND (
                    :q IS NULL OR :q = '' OR
                    LOWER(COALESCE(t.merchant, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR
                    LOWER(COALESCE(t.note, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR
                    LOWER(COALESCE(t.upiApp, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR
                    LOWER(COALESCE(t.referenceId, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                  )
            """)
    Page<Transaction> search(
            @Param("status") TransactionStatus status,
            @Param("type") TransactionType type,
            @Param("categoryId") Long categoryId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("q") String q,
            Pageable pageable
    );

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.status = com.spendwise.model.TransactionStatus.CONFIRMED
              AND t.type = :type
              AND t.occurredAt >= :from
              AND t.occurredAt < :to
            """)
    BigDecimal sumByTypeBetween(
            @Param("type") TransactionType type,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.status = com.spendwise.model.TransactionStatus.CONFIRMED
              AND t.type = com.spendwise.model.TransactionType.DEBIT
              AND t.category.id = :categoryId
              AND t.occurredAt >= :from
              AND t.occurredAt < :to
            """)
    BigDecimal sumDebitsByCategoryBetween(
            @Param("categoryId") Long categoryId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            SELECT t.category.name, COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.status = com.spendwise.model.TransactionStatus.CONFIRMED
              AND t.type = com.spendwise.model.TransactionType.DEBIT
              AND t.category IS NOT NULL
              AND t.occurredAt >= :from
              AND t.occurredAt < :to
            GROUP BY t.category.name
            ORDER BY SUM(t.amount) DESC
            """)
    List<Object[]> spendByCategory(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    List<Transaction> findByOccurredAtGreaterThanEqualAndOccurredAtLessThanAndStatusOrderByOccurredAtDesc(
            LocalDateTime from,
            LocalDateTime to,
            TransactionStatus status
    );

    long countByStatus(TransactionStatus status);
}
