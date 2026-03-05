package com.lms.loan.audit;

import com.lms.loan.constant.AuditConstants;
import org.slf4j.MDC;

/**
 * Holds request-level audit metadata for correlation across logs.
 */
public final class AuditRequestContext {

    private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> SESSION_ID = new ThreadLocal<>();

    private AuditRequestContext() {
    }

    public static void setRequestId(String requestId) {
        REQUEST_ID.set(requestId);
        if (requestId != null) {
            MDC.put(AuditConstants.MDC_REQUEST_ID, requestId);
        }
    }

    public static void setSessionId(String sessionId) {
        SESSION_ID.set(sessionId);
        if (sessionId != null) {
            MDC.put(AuditConstants.MDC_SESSION_ID, sessionId);
        }
    }

    public static String getRequestId() {
        return REQUEST_ID.get();
    }

    public static String getSessionId() {
        return SESSION_ID.get();
    }

    public static void clear() {
        REQUEST_ID.remove();
        SESSION_ID.remove();
        MDC.remove(AuditConstants.MDC_REQUEST_ID);
        MDC.remove(AuditConstants.MDC_SESSION_ID);
    }
}
