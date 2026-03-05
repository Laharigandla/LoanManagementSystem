package com.lms.loan.service;

import com.lms.loan.constant.PaymentConstants;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.Payment;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.enum_.PaymentStatus;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.exception.LoanNotFoundException;
import com.lms.loan.exception.RepaymentScheduleNotFoundException;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.PaymentRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.dto.response.CheckoutSessionResponse;
import com.lms.loan.dto.response.CheckoutSessionStatusResponse;
import com.lms.loan.dto.request.PaymentConfirmRequest;
import com.lms.loan.dto.request.PaymentCreateRequest;
import com.lms.loan.dto.response.PaymentIntentResponse;
import com.lms.loan.dto.response.PaymentResponse;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.PaymentIntent;
import com.stripe.model.checkout.Session;
import com.stripe.param.PaymentIntentConfirmParams;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StripePaymentService {

    private final PaymentRepository paymentRepository;
    private final LoanRepository loanRepository;
    private final RepaymentScheduleRepository scheduleRepository;

    @Value("${stripe.publishable-key}")
    private String publishableKey;

    @Value("${stripe.currency:INR}")
    private String currency;

    @Value("${stripe.frontend-base-url:http://localhost:3000}")
    private String frontendBaseUrl;

    public PaymentIntentResponse createPaymentIntent(PaymentCreateRequest request, String actor, boolean adminUser) throws StripeException {
        ValidatedPaymentContext context = validateAndNormalizePaymentRequest(request, actor, adminUser);
        BigDecimal scaledAmount = request.getAmount()
                .multiply(BigDecimal.valueOf(PaymentConstants.AMOUNT_MULTIPLIER));
        long amountInPaise = scaledAmount.setScale(0, RoundingMode.HALF_UP).longValueExact();

        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setCurrency(currency.toLowerCase(Locale.ROOT))
                .setAmount(amountInPaise)
                .setReceiptEmail(request.getCustomerEmail())
                .putMetadata("customerId", context.loan.getCustomerId())
                .putMetadata("loanId", context.loan.getLoanId())
                .putMetadata("purpose", request.getPurpose())
                .build();

        PaymentIntent intent = PaymentIntent.create(params);

        return PaymentIntentResponse.builder()
                .paymentId("PAY-" + UUID.randomUUID())
                .stripePaymentIntentId(intent.getId())
                .clientSecret(intent.getClientSecret())
                .stripePublishableKey(publishableKey)
                .amount(request.getAmount())
                .amountInPaise(amountInPaise)
                .currency(currency)
                .status(intent.getStatus())
                .receipt(PaymentConstants.STRIPE_RECEIPT_PREFIX + intent.getId())
                .customerEmail(request.getCustomerEmail())
                .description(request.getDescription())
                .message(PaymentConstants.MSG_PAYMENT_CREATED)
                .build();
    }

    public CheckoutSessionResponse createCheckoutSession(PaymentCreateRequest request, String actor, boolean adminUser) throws StripeException {
        ValidatedPaymentContext context = validateAndNormalizePaymentRequest(request, actor, adminUser);
        BigDecimal scaledAmount = request.getAmount()
                .multiply(BigDecimal.valueOf(PaymentConstants.AMOUNT_MULTIPLIER));
        long amountInPaise = scaledAmount.setScale(0, RoundingMode.HALF_UP).longValueExact();

        String scheduleId = valueOrEmpty(context.schedule != null ? context.schedule.getScheduleId() : request.getEmiScheduleId());
        String loanId = context.loan.getLoanId();
        String amount = request.getAmount().toPlainString();
        String purpose = valueOrEmpty(request.getPurpose());

        String successUrl = frontendBaseUrl
                + "/payment-success?session_id={CHECKOUT_SESSION_ID}";

        String cancelUrl = frontendBaseUrl
                + "/payment-cancelled";

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .setCustomerEmail(request.getCustomerEmail())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(currency.toLowerCase(Locale.ROOT))
                                .setUnitAmount(amountInPaise)
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("EMI Payment")
                                        .setDescription("Loan EMI payment for schedule " + scheduleId)
                                        .build())
                                .build())
                        .build())
                .putMetadata("customerId", context.loan.getCustomerId())
                .putMetadata("loanId", loanId)
                .putMetadata("scheduleId", scheduleId)
                .putMetadata("amount", amount)
                .putMetadata("purpose", purpose)
                .build();

        Session session = Session.create(params);

        Payment payment = Payment.builder()
                .paymentId("PAY-" + UUID.randomUUID())
                // keep unique index constraints satisfied before webhook updates real PI id
                .stripePaymentIntentId("PENDING_" + session.getId())
                .stripeCheckoutSessionId(session.getId())
                .customerId(context.loan.getCustomerId())
                .loanId(context.loan.getLoanId())
                .emiScheduleId(context.schedule != null ? context.schedule.getScheduleId() : null)
                .amount(request.getAmount())
                .currency(currency.toUpperCase(Locale.ROOT))
                .status(PaymentStatus.PENDING)
                .description(request.getDescription())
                .purpose(request.getPurpose())
                .customerName(request.getCustomerName())
                .customerEmail(request.getCustomerEmail())
                .customerPhone(request.getCustomerPhone())
                .createdAt(java.time.Instant.now())
                .createdBy(actor)
                .build();
        paymentRepository.save(payment);

        return CheckoutSessionResponse.builder()
                .sessionId(session.getId())
                .url(session.getUrl())
                .status(session.getStatus())
                .paymentStatus(session.getPaymentStatus())
                .message("Stripe checkout session created successfully")
                .build();
    }

    public CheckoutSessionStatusResponse getCheckoutSessionStatus(String sessionId, String actor, boolean adminUser) throws StripeException {
        Payment payment = paymentRepository.findByStripeCheckoutSessionId(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Checkout session not found."));
        assertCustomerOwnership(payment.getCustomerId(), actor, adminUser);

        Session session = Session.retrieve(sessionId);
        Map<String, String> metadata = session.getMetadata();

        return CheckoutSessionStatusResponse.builder()
                .sessionId(session.getId())
                .status(session.getStatus())
                .paymentStatus(session.getPaymentStatus())
                .paymentIntentId(session.getPaymentIntent())
                .amount(payment.getAmount() != null ? payment.getAmount() : toDecimal(session.getAmountTotal()))
                .currency(session.getCurrency() != null ? session.getCurrency().toUpperCase(Locale.ROOT) : currency)
                .customerEmail(session.getCustomerDetails() != null ? session.getCustomerDetails().getEmail() : null)
                .loanId(payment.getLoanId() != null ? payment.getLoanId() : metadata != null ? metadata.get("loanId") : null)
                .scheduleId(payment.getEmiScheduleId() != null ? payment.getEmiScheduleId() : metadata != null ? metadata.get("scheduleId") : null)
                .build();
    }

    public PaymentResponse confirmPayment(PaymentConfirmRequest request) throws StripeException {
        PaymentIntent intent = PaymentIntent.retrieve(request.getStripePaymentIntentId());

        PaymentIntentConfirmParams.Builder confirmBuilder = PaymentIntentConfirmParams.builder();
        if (StringUtils.hasText(request.getPaymentMethodId())) {
            confirmBuilder.setPaymentMethod(request.getPaymentMethodId());
        }

        PaymentIntent confirmed = intent.confirm(confirmBuilder.build());

        Charge charge = null;
        if (confirmed.getLatestCharge() != null) {
            charge = Charge.retrieve(confirmed.getLatestCharge());
        }

        String cardBrand = null;
        String cardLast4 = null;
        if (charge != null && charge.getPaymentMethodDetails() != null
                && charge.getPaymentMethodDetails().getCard() != null) {
            cardBrand = charge.getPaymentMethodDetails().getCard().getBrand();
            cardLast4 = charge.getPaymentMethodDetails().getCard().getLast4();
        }

        PaymentResponse.PaymentResponseBuilder builder = PaymentResponse.builder()
                .paymentId(confirmed.getId())
                .stripePaymentIntentId(confirmed.getId())
                .status(confirmed.getStatus())
                .amount(toDecimal(confirmed.getAmountReceived() != null ? confirmed.getAmountReceived() : confirmed.getAmount()))
                .currency(currency)
                .cardBrand(cardBrand)
                .cardLast4(cardLast4)
                .receiptUrl(charge != null ? charge.getReceiptUrl() : null)
                .message(PaymentConstants.MSG_PAYMENT_SUCCESS);

        return builder.build();
    }

    private BigDecimal toDecimal(Long amount) {
        if (amount == null) {
            return null;
        }
        return BigDecimal.valueOf(amount).divide(BigDecimal.valueOf(PaymentConstants.AMOUNT_MULTIPLIER));
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private ValidatedPaymentContext validateAndNormalizePaymentRequest(PaymentCreateRequest request, String actor, boolean adminUser) {
        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException("Loan not found with id: " + request.getLoanId()));
        if (!loan.getCustomerId().equals(request.getCustomerId())) {
            throw new AccessDeniedException("Customer does not own the requested loan.");
        }
        assertCustomerOwnership(loan.getCustomerId(), actor, adminUser);

        RepaymentSchedule schedule = null;
        if (StringUtils.hasText(request.getEmiScheduleId())) {
            schedule = scheduleRepository.findById(request.getEmiScheduleId())
                    .orElseThrow(() -> new RepaymentScheduleNotFoundException(
                            "Repayment schedule not found with id: " + request.getEmiScheduleId()));
            if (!loan.getLoanId().equals(schedule.getLoanId())) {
                throw new AccessDeniedException("Schedule does not belong to the specified loan.");
            }
            if (schedule.getStatus() == RepaymentStatus.PAID) {
                throw new IllegalArgumentException("The selected repayment schedule is already settled.");
            }
            request.setAmount(schedule.calculateTotalDue());
        }

        request.setCustomerId(loan.getCustomerId());
        request.setLoanId(loan.getLoanId());
        return new ValidatedPaymentContext(loan, schedule);
    }

    private void assertCustomerOwnership(String customerId, String actor, boolean adminUser) {
        if (adminUser) {
            return;
        }
        if (!StringUtils.hasText(actor) || !customerId.equals(actor)) {
            throw new AccessDeniedException("You are not authorized to perform payment operations for this customer.");
        }
    }

    private record ValidatedPaymentContext(Loan loan, RepaymentSchedule schedule) {
    }
}
