package com.lms.loan.repository;
//resolved1
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.TransactionStatus;

@Repository
public interface TransactionRepository extends MongoRepository<Transaction, String> {

    /**
     * Find all transactions for a loan
     */
    List<Transaction> findByLoanIdOrderByTransactionDateDesc(String loanId);

    /**
     * Find all transactions for a schedule (including retries)
     */
    List<Transaction> findByScheduleIdOrderByTransactionDateDesc(String scheduleId);

    Page<Transaction> findByLoanIdInOrderByTransactionDateDesc(List<String> loanIds, Pageable pageable);

    /**
     * Find successful transaction for a schedule
     */
    Optional<Transaction> findFirstByScheduleIdAndStatusOrderByTransactionDateDesc(
            String scheduleId, TransactionStatus status);

    /**
     * Find transactions by status
     */
    Page<Transaction> findByStatus(TransactionStatus status, Pageable pageable);

    /**
     * Find transactions by status before a cutoff time.
     */
    List<Transaction> findByStatusAndTransactionDateBefore(
            TransactionStatus status, LocalDateTime cutoff);

    /**
     * Find transactions in date range
     */
    List<Transaction> findByTransactionDateBetween(
            LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Count successful transactions for a loan
     */
    long countByLoanIdAndStatus(String loanId, TransactionStatus status);

    /**
     * Find transaction by payment gateway reference
     */
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);


    Optional<Transaction> findByPaymentGatewayReference(String reference);

    Page<Transaction> findByStatusIn(List<TransactionStatus> statuses, Pageable pageable);

    Page<Transaction> findBySuspiciousTrue(Pageable pageable);
}
