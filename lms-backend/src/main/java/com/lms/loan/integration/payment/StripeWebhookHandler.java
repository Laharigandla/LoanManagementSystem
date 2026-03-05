package com.lms.loan.integration.payment;

import com.lms.loan.constant.PaymentConstants;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.Payment;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Refund;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.PaymentMethod;
import com.lms.loan.enum_.PaymentStatus;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.enum_.RefundStatus;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.PaymentRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.RefundRepository;
import com.lms.loan.service.NotificationService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.*;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class StripeWebhookHandler {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final LoanRepository loanRepository;
    private final NotificationService notificationService;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    /**
     * Handle webhook event
     */
    public void handleWebhookEvent(String payload, String signature) {

        Event event;

        try {
            // Verify webhook signature
            event = Webhook.constructEvent(payload, signature, webhookSecret);
        } catch (SignatureVerificationException e) {
            log.error("❌ Invalid webhook signature", e);
            throw new RuntimeException("Invalid webhook signature", e);
        }

        log.info("📨 Processing webhook event: type={}", event.getType());

        switch (event.getType()) {
            case PaymentConstants.WEBHOOK_PAYMENT_INTENT_SUCCEEDED:
                handlePaymentIntentSucceeded(event);
                break;

            case PaymentConstants.WEBHOOK_PAYMENT_INTENT_FAILED:
                handlePaymentIntentFailed(event);
                break;

            case PaymentConstants.WEBHOOK_CHARGE_SUCCEEDED:
                handleChargeSucceeded(event);
                break;

            case PaymentConstants.WEBHOOK_CHARGE_FAILED:
                handleChargeFailed(event);
                break;

            case PaymentConstants.WEBHOOK_CHARGE_REFUNDED:
                handleChargeRefunded(event);
                break;

            case PaymentConstants.WEBHOOK_CHECKOUT_SESSION_COMPLETED:
                handleCheckoutSessionCompleted(event);
                break;

            default:
                log.debug("Unhandled webhook event type: {}", event.getType());
        }
    }

    /**
     * Handle payment_intent.succeeded event
     */
    private void handlePaymentIntentSucceeded(Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElseThrow(() -> new RuntimeException("Failed to deserialize PaymentIntent"));

        log.info("✅ Payment Intent succeeded: {}", paymentIntent.getId());

        paymentRepository.findByStripePaymentIntentId(paymentIntent.getId())
                .ifPresent(payment -> {
                    if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
                        payment.setStatus(PaymentStatus.SUCCEEDED);
                        payment.setSucceededAt(Instant.now());

                        String latestChargeId = paymentIntent.getLatestCharge();

                        if (latestChargeId != null) {
                            try {
                                Charge charge = Charge.retrieve(latestChargeId);

                                payment.setStripeChargeId(charge.getId());
                                payment.setReceiptUrl(charge.getReceiptUrl());

                                if (charge.getPaymentMethodDetails() != null) {
                                    Charge.PaymentMethodDetails pmDetails =
                                            charge.getPaymentMethodDetails();
                                    String type = pmDetails.getType();

                                    if ("card".equals(type) && pmDetails.getCard() != null) {
                                        payment.setMethod(PaymentMethod.CARD);
                                        payment.setCardBrand(pmDetails.getCard().getBrand());
                                        payment.setCardLast4(pmDetails.getCard().getLast4());
                                    } else if ("upi".equals(type)) {
                                        payment.setMethod(PaymentMethod.UPI);
                                    } else if ("wallet".equals(type)) {
                                        payment.setMethod(PaymentMethod.WALLET);
                                    } else if ("netbanking".equals(type)) {
                                        payment.setMethod(PaymentMethod.NET_BANKING);
                                    } else if ("bank_transfer".equals(type)) {
                                        payment.setMethod(PaymentMethod.BANK_TRANSFER);
                                    } else {
                                        payment.setMethod(PaymentMethod.CARD);
                                        log.warn("Unknown payment method type: {}", type);
                                    }
                                }

                            } catch (com.stripe.exception.StripeException e) {
                                log.error("❌ Failed to retrieve charge details", e);
                            }
                        }

                        paymentRepository.save(payment);

                        notificationService.createNotification(
                                com.lms.loan.enum_.NotificationType.PAYMENT_SUCCESS,
                                payment.getCustomerId(),
                                Map.of(
                                        "amount", payment.getAmount().toString(),
                                        "transactionId", payment.getStripePaymentIntentId()
                                )
                        );

                        log.info("✅ Payment updated to succeeded: {}", payment.getPaymentId());
                    }
                });
    }

    /**
     * Handle payment_intent.payment_failed event
     */
    private void handlePaymentIntentFailed(Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElseThrow(() -> new RuntimeException("Failed to deserialize PaymentIntent"));

        log.warn("❌ Payment Intent failed: {}", paymentIntent.getId());

        paymentRepository.findByStripePaymentIntentId(paymentIntent.getId())
                .ifPresent(payment -> {
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setFailedAt(Instant.now());

                    // ✅ UPDATED for new Stripe SDK
                    StripeError lastPaymentError = paymentIntent.getLastPaymentError();
                    if (lastPaymentError != null) {
                        payment.setErrorCode(lastPaymentError.getCode());
                        payment.setErrorMessage(lastPaymentError.getMessage());
                    }

                    paymentRepository.save(payment);

                    notificationService.createNotification(
                            com.lms.loan.enum_.NotificationType.PAYMENT_FAILED,
                            payment.getCustomerId(),
                            Map.of(
                                    "amount", payment.getAmount().toString(),
                                    "reason", payment.getErrorMessage() != null
                                            ? payment.getErrorMessage()
                                            : "Unknown"
                            )
                    );

                    log.info("✅ Payment updated to failed: {}", payment.getPaymentId());
                });
    }

    /**
     * Handle charge.succeeded event
     */
    private void handleChargeSucceeded(Event event) {
        Charge charge = (Charge) event.getDataObjectDeserializer()
                .getObject()
                .orElseThrow(() -> new RuntimeException("Failed to deserialize Charge"));

        log.info("✅ Charge succeeded: {}", charge.getId());

        String paymentIntentId = charge.getPaymentIntent();

        if (paymentIntentId != null) {
            paymentRepository.findByStripePaymentIntentId(paymentIntentId)
                    .ifPresent(payment -> {
                        if (payment.getStripeChargeId() == null) {
                            payment.setStripeChargeId(charge.getId());
                            payment.setReceiptUrl(charge.getReceiptUrl());
                            paymentRepository.save(payment);

                            log.info("✅ Updated payment with charge details: {}",
                                    payment.getPaymentId());
                        }
                    });
        }
    }

    /**
     * Handle charge.failed event
     */
    private void handleChargeFailed(Event event) {
        Charge charge = (Charge) event.getDataObjectDeserializer()
                .getObject()
                .orElseThrow(() -> new RuntimeException("Failed to deserialize Charge"));

        log.warn("❌ Charge failed: {}", charge.getId());

        String paymentIntentId = charge.getPaymentIntent();

        if (paymentIntentId != null) {
            paymentRepository.findByStripePaymentIntentId(paymentIntentId)
                    .ifPresent(payment -> {
                        if (payment.getStatus() != PaymentStatus.FAILED) {
                            payment.setStatus(PaymentStatus.FAILED);
                            payment.setFailedAt(Instant.now());
                            payment.setErrorCode(charge.getFailureCode());
                            payment.setErrorMessage(charge.getFailureMessage());
                            paymentRepository.save(payment);

                            log.info("✅ Payment marked as failed: {}", payment.getPaymentId());
                        }
                    });
        }
    }

    /**
     * Handle charge.refunded event
     */
    private void handleChargeRefunded(Event event) {
        Charge charge = (Charge) event.getDataObjectDeserializer()
                .getObject()
                .orElseThrow(() -> new RuntimeException("Failed to deserialize Charge"));

        log.info("↩️ Charge refunded: {}", charge.getId());

        paymentRepository.findByStripeChargeId(charge.getId())
                .ifPresent(payment -> {
                    RefundCollection refunds = charge.getRefunds();

                    if (refunds != null && refunds.getData() != null && !refunds.getData().isEmpty()) {
                        for (com.stripe.model.Refund stripeRefund : refunds.getData()) {
                            refundRepository.findByStripeRefundId(stripeRefund.getId())
                                    .ifPresent(refund -> {
                                        String refundStatus = stripeRefund.getStatus();

                                        if ("succeeded".equals(refundStatus)) {
                                            refund.setStatus(RefundStatus.SUCCEEDED);
                                            refund.setSucceededAt(Instant.now());
                                        } else if ("failed".equals(refundStatus)) {
                                            refund.setStatus(RefundStatus.FAILED);
                                        } else if ("pending".equals(refundStatus)) {
                                            refund.setStatus(RefundStatus.PENDING);
                                        }

                                        refundRepository.save(refund);
                                        log.info("✅ Refund status updated: {}", refund.getRefundId());
                                    });
                        }
                    }

                    log.info("✅ Processed refund event for payment: {}", payment.getPaymentId());
                });
    }

    private void handleCheckoutSessionCompleted(Event event) {
        Session session = (Session) event.getDataObjectDeserializer()
                .getObject()
                .orElseThrow(() -> new RuntimeException("Failed to deserialize checkout session"));

        log.info("Checkout session completed: {}", session.getId());

        paymentRepository.findByStripeCheckoutSessionId(session.getId())
                .ifPresent(payment -> {
                    payment.setStripePaymentIntentId(session.getPaymentIntent());
                    payment.setUpdatedAt(Instant.now());
                    if ("paid".equalsIgnoreCase(session.getPaymentStatus())) {
                        payment.setStatus(PaymentStatus.SUCCEEDED);
                        payment.setSucceededAt(Instant.now());
                        settleFromCheckoutIfPending(payment);
                    } else {
                        payment.setStatus(PaymentStatus.PROCESSING);
                    }
                    paymentRepository.save(payment);
                });
    }

    private void settleFromCheckoutIfPending(Payment payment) {
        if (payment.getEmiScheduleId() == null || payment.getEmiScheduleId().isBlank()) {
            return;
        }

        RepaymentSchedule schedule = scheduleRepository.findById(payment.getEmiScheduleId()).orElse(null);
        if (schedule == null || schedule.getStatus() == RepaymentStatus.PAID) {
            return;
        }

        Loan loan = loanRepository.findById(schedule.getLoanId()).orElse(null);
        if (loan == null || loan.getStatus() != LoanStatus.ACTIVE) {
            return;
        }
        if (!loan.getLoanId().equals(payment.getLoanId())
                || !loan.getCustomerId().equals(payment.getCustomerId())) {
            log.warn("Skipping checkout settlement due to ownership mismatch: paymentId={}", payment.getPaymentId());
            return;
        }
        if (payment.getAmount() == null || payment.getAmount().compareTo(schedule.calculateTotalDue()) != 0) {
            log.warn("Skipping checkout settlement due to amount mismatch: paymentId={}", payment.getPaymentId());
            return;
        }

        schedule.markAsPaid(
                payment.getAmount(),
                "STRIPE-" + payment.getStripeCheckoutSessionId(),
                LocalDate.now(),
                "STRIPE_WEBHOOK");
        scheduleRepository.save(schedule);

        loan.recordPayment(schedule.getPrincipalAmount(), schedule.getPenaltyAmount());
        long pendingCount = scheduleRepository.countByLoanIdAndStatus(loan.getLoanId(), RepaymentStatus.PENDING);
        if (pendingCount == 0) {
            loan.setStatus(LoanStatus.CLOSED);
            loan.setOutstandingPrincipal(BigDecimal.ZERO);
        }
        loan.setUpdatedBy("STRIPE_WEBHOOK");
        loanRepository.save(loan);
    }
}
