package com.lms.loan.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class PaymentIdGenerator {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private PaymentIdGenerator() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Generate payment receipt number
     * Format: RCPT_20240115103000_ABC123
     */
    public static String generateReceipt() {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String random = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "RCPT_" + timestamp + "_" + random;
    }

    /**
     * Generate short unique ID
     */
    public static String generateShortId() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}