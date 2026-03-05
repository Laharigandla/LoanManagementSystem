package com.lms.loan.constant;

public final class AuditConstants {

    private AuditConstants() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static final String SYSTEM_USER = "SYSTEM";
    public static final String ADMIN_USER = "ADMIN";
    public static final String CUSTOMER_USER = "CUSTOMER";
    public static final String ANONYMOUS_USER = "ANONYMOUS";

    // Roles
    public static final String ROLE_SYSTEM = "SYSTEM";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_ANONYMOUS = "ANONYMOUS";

    // Entity types
    public static final String ENTITY_API_REQUEST = "API_REQUEST";
    public static final String ENTITY_CUSTOMER = "CUSTOMER";
    public static final String ENTITY_APPLICATION = "APPLICATION";
    public static final String ENTITY_LOAN = "LOAN";
    public static final String ENTITY_DISBURSEMENT = "DISBURSEMENT";
    public static final String ENTITY_TRANSACTION = "TRANSACTION";
    public static final String ENTITY_REPAYMENT_SCHEDULE = "REPAYMENT_SCHEDULE";
    public static final String ENTITY_DOCUMENT = "DOCUMENT";
    public static final String ENTITY_KYC = "KYC";
    public static final String ENTITY_TWO_FACTOR_AUTH = "TWO_FACTOR_AUTH";
    public static final String ENTITY_REFRESH_TOKEN = "REFRESH_TOKEN";
    public static final String ENTITY_FILE = "FILE";
    public static final String ENTITY_FORECLOSURE = "FORECLOSURE";
    public static final String ENTITY_DATABASE = "DATABASE";

    // Actions
    public static final String ACTION_CREATED = "CREATED";
    public static final String ACTION_UPDATED = "UPDATED";
    public static final String ACTION_DELETED = "DELETED";
    public static final String ACTION_DB_CREATED = "DB_CREATED";
    public static final String ACTION_DB_UPDATED = "DB_UPDATED";
    public static final String ACTION_DB_DELETED = "DB_DELETED";

    // Headers
    public static final String HEADER_REQUEST_ID = "X-Request-Id";
    public static final String HEADER_SESSION_ID = "X-Session-Id";

    // MDC keys
    public static final String MDC_REQUEST_ID = "requestId";
    public static final String MDC_SESSION_ID = "sessionId";
}
