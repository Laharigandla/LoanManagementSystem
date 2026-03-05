package com.lms.loan.constant;

public final class IdempotencyConstants {

    private IdempotencyConstants() {}

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    public static final long DEFAULT_TTL_HOURS = 24;
}
