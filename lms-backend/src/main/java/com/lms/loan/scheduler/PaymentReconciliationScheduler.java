package com.lms.loan.scheduler;

import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.TransactionStatus;
import com.lms.loan.integration.payment.StripeService;
import com.lms.loan.repository.TransactionRepository;
import com.stripe.model.PaymentIntent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentReconciliationScheduler {

    private final TransactionRepository transactionRepository;
    private final StripeService stripeService;

    /**
     * Reconcile initiated Stripe transactions older than 1 hour.
     */
    @Scheduled(cron = "0 */30 * * * *")
    public void reconcilePendingPayments() {
        log.info("Starting payment reconciliation job");

        LocalDateTime cutoff = LocalDateTime.now().minus(1, ChronoUnit.HOURS);
        List<Transaction> initiatedTransactions = transactionRepository
                .findByStatusAndTransactionDateBefore(TransactionStatus.INITIATED, cutoff);

        if (initiatedTransactions.isEmpty()) {
            log.info("No initiated transactions found for reconciliation");
            return;
        }

        log.info("Found {} initiated transactions to reconcile", initiatedTransactions.size());

        for (Transaction transaction : initiatedTransactions) {
            try {
                reconcileTransaction(transaction);
            } catch (Exception e) {
                log.error("Failed to reconcile transaction: {}", transaction.getTransactionId(), e);
            }
        }

        log.info("Payment reconciliation completed");
    }

    private void reconcileTransaction(Transaction transaction) {
        String paymentIntentId = transaction.getPaymentGatewayReference();
        if (paymentIntentId == null || paymentIntentId.isBlank() || !paymentIntentId.startsWith("pi_")) {
            markStaleAsFailed(transaction, "Missing Stripe payment intent reference");
            return;
        }

        PaymentIntent paymentIntent = stripeService.retrievePaymentIntent(paymentIntentId);
        TransactionStatus mappedStatus = mapStripeStatus(paymentIntent.getStatus());

        if (mappedStatus != transaction.getStatus()) {
            log.info(
                    "Updating transaction {} status from {} to {}",
                    transaction.getTransactionId(),
                    transaction.getStatus(),
                    mappedStatus
            );
            transaction.setStatus(mappedStatus);
            if (mappedStatus == TransactionStatus.FAILED && paymentIntent.getLastPaymentError() != null) {
                transaction.setFailureReason(paymentIntent.getLastPaymentError().getMessage());
            }
            transactionRepository.save(transaction);
        }

        if (transaction.getStatus() == TransactionStatus.INITIATED &&
                transaction.getTransactionDate() != null &&
                transaction.getTransactionDate().isBefore(LocalDateTime.now().minus(24, ChronoUnit.HOURS))) {
            markStaleAsFailed(transaction, "Payment timeout - no response");
        }
    }

    private void markStaleAsFailed(Transaction transaction, String reason) {
        if (transaction.getStatus() == TransactionStatus.SUCCESS ||
                transaction.getStatus() == TransactionStatus.FAILED) {
            return;
        }

        log.warn("Marking stale transaction as failed: {}", transaction.getTransactionId());
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason(reason);
        transactionRepository.save(transaction);
    }

    private TransactionStatus mapStripeStatus(String stripeStatus) {
        return switch (stripeStatus) {
            case "succeeded" -> TransactionStatus.SUCCESS;
            case "requires_payment_method",
                 "requires_confirmation",
                 "requires_action",
                 "processing" -> TransactionStatus.INITIATED;
            case "canceled",
                 "payment_failed" -> TransactionStatus.FAILED;
            default -> TransactionStatus.FAILED;
        };
    }
}
