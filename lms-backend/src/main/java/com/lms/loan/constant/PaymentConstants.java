package com.lms.loan.constant;

public final class PaymentConstants {

    private PaymentConstants() {
    }

    public static final String DEFAULT_CURRENCY = "INR";
    public static final int AMOUNT_MULTIPLIER = 100;
    public static final String STRIPE_RECEIPT_PREFIX = "RCPT_";

    public static final String MSG_PAYMENT_CREATED = "Payment intent created successfully";
    public static final String MSG_PAYMENT_SUCCESS = "Payment confirmed successfully";
    public static final String ERR_STRIPE_API = "Stripe API error: ";
    public static final String ERR_REFUND_FAILED = "Refund failed: ";
    public static final String ERR_PAYMENT_NOT_FOUND = "Payment not found: ";
    public static final String ERR_PAYMENT_ALREADY_PROCESSED = "Payment already processed";

    public static final String WEBHOOK_PAYMENT_INTENT_SUCCEEDED = "payment_intent.succeeded";
    public static final String WEBHOOK_PAYMENT_INTENT_FAILED = "payment_intent.payment_failed";
    public static final String WEBHOOK_CHARGE_SUCCEEDED = "charge.succeeded";
    public static final String WEBHOOK_CHARGE_FAILED = "charge.failed";
    public static final String WEBHOOK_CHARGE_REFUNDED = "charge.refunded";
    public static final String WEBHOOK_CHECKOUT_SESSION_COMPLETED = "checkout.session.completed";
}
