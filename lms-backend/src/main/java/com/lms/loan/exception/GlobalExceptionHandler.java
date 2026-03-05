package com.lms.loan.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.lms.loan.constant.ErrorConstants;
import com.lms.loan.dto.response.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
//resolved1
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ========================================
    // CUSTOMER EXCEPTIONS
    // ========================================

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleCustomerNotFound(
            CustomerNotFoundException ex, HttpServletRequest request) {

        log.error("CustomerNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.CUSTOMER_NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(DuplicateCustomerException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateCustomer(
            DuplicateCustomerException ex, HttpServletRequest request) {

        log.error("DuplicateCustomerException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.CUSTOMER_DUPLICATE,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    // ========================================
    // KYC EXCEPTIONS
    // ========================================

    @ExceptionHandler(KycNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleKycNotFound(
            KycNotFoundException ex, HttpServletRequest request) {

        log.error("KycNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.KYC_NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(IdempotencyKeyMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleIdempotencyKeyMismatch(
            IdempotencyKeyMismatchException ex) {

        ApiResponse<Object> response = ApiResponse.builder()
                .success(false)
                .message(ex.getMessage())
                .errorCode("IDEMPOTENCY_KEY_MISMATCH")
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    @ExceptionHandler(DuplicateRequestException.class)
    public ResponseEntity<ApiResponse<Object>> handleDuplicateRequest(
            DuplicateRequestException ex) {

        ApiResponse<Object> response = ApiResponse.builder()
                .success(false)
                .message(ex.getMessage())
                .errorCode("DUPLICATE_REQUEST")
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }



    @ExceptionHandler(DuplicateKycException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateKyc(
            DuplicateKycException ex, HttpServletRequest request) {

        log.error("DuplicateKycException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.KYC_DUPLICATE,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(InvalidKycStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidKycStatus(
            InvalidKycStatusException ex, HttpServletRequest request) {

        log.error("InvalidKycStatusException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.KYC_INVALID_STATUS,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // ========================================
    // APPLICATION EXCEPTIONS
    // ========================================

    @ExceptionHandler(ApplicationNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleApplicationNotFound(
            ApplicationNotFoundException ex, HttpServletRequest request) {

        log.error("ApplicationNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.APPLICATION_NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(DuplicateApplicationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateApplication(
            DuplicateApplicationException ex, HttpServletRequest request) {

        log.error("DuplicateApplicationException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.APPLICATION_DUPLICATE,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(InvalidApplicationStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidApplicationState(
            InvalidApplicationStateException ex, HttpServletRequest request) {

        log.error("InvalidApplicationStateException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.APPLICATION_INVALID_STATE,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    // ========================================
    // LOAN EXCEPTIONS
    // ========================================

    @ExceptionHandler(LoanNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleLoanNotFound(
            LoanNotFoundException ex, HttpServletRequest request) {

        log.error("LoanNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.LOAN_NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(InvalidLoanStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidLoanState(
            InvalidLoanStateException ex, HttpServletRequest request) {

        log.error("InvalidLoanStateException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.LOAN_INVALID_STATE,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    @ExceptionHandler(InvalidLoanTypeException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidLoanType(
            InvalidLoanTypeException ex, HttpServletRequest request) {

        ApiResponse<Void> response = ApiResponse.error(
                "INVALID_LOAN_TYPE",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(EmiCalculationException.class)
    public ResponseEntity<ApiResponse<Void>> handleEmiCalculation(
            EmiCalculationException ex, HttpServletRequest request) {

        ApiResponse<Void> response = ApiResponse.error(
                "EMI_CALCULATION_ERROR",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // ========================================
    // REPAYMENT SCHEDULE EXCEPTIONS
    // ========================================

    @ExceptionHandler(RepaymentScheduleNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleScheduleNotFound(
            RepaymentScheduleNotFoundException ex, HttpServletRequest request) {

        log.error("RepaymentScheduleNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.SCHEDULE_NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    // ========================================
    // TRANSACTION EXCEPTIONS
    // ========================================

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleTransactionNotFound(
            TransactionNotFoundException ex, HttpServletRequest request) {

        log.error("TransactionNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.TRANSACTION_NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(InvalidTransactionException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidTransaction(
            InvalidTransactionException ex, HttpServletRequest request) {

        log.error("InvalidTransactionException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.TRANSACTION_INVALID,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }
    @ExceptionHandler(DisbursementNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleDisbursementNotFound(DisbursementNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("DISBURSEMENT_NOT_FOUND", ex.getMessage()));
    }

    @ExceptionHandler(DuplicateDisbursementException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateDisbursement(DuplicateDisbursementException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("DISBURSEMENT_DUPLICATE", ex.getMessage()));
    }

    @ExceptionHandler(InvalidDisbursementStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDisbursementState(InvalidDisbursementStateException ex) {
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ApiResponse.error("DISBURSEMENT_INVALID_STATE", ex.getMessage()));
    }

    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccountLocked(AccountLockedException ex) {
        return ResponseEntity
                .status(HttpStatus.LOCKED)
                .body(ApiResponse.error("ACCOUNT_LOCKED", ex.getMessage()));
    }

    @ExceptionHandler(TwoFactorRequiredException.class)
    public ResponseEntity<ApiResponse<Void>> handleTwoFactorRequired(TwoFactorRequiredException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("TWO_FACTOR_REQUIRED", ex.getMessage()));
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidToken(InvalidTokenException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("INVALID_TOKEN", ex.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("ACCESS_DENIED", "You are not allowed to access this resource"));
    }

    // ============================================
// IDEMPOTENCY EXCEPTION
// ============================================

    // ========================================
    // VALIDATION ERRORS
    // ========================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        log.error("Validation failed: {}", ex.getMessage());

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        fieldErrors.put(error.getField(), error.getDefaultMessage())
                );

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.VALIDATION_ERROR,
                "Validation failed",
                fieldErrors
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableJson(
            HttpMessageNotReadableException ex, HttpServletRequest request) {

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.VALIDATION_ERROR,
                "Invalid request payload"
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler({
            InvalidDocumentException.class,
            DocumentUploadException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleBadRequestExceptions(
            RuntimeException ex, HttpServletRequest request) {

        log.error("Bad request exception: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.VALIDATION_ERROR,
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleDocumentNotFound(
            DocumentNotFoundException ex, HttpServletRequest request) {

        ApiResponse<Void> response = ApiResponse.error(
                "DOCUMENT_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(
            NoResourceFoundException ex, HttpServletRequest request) {

        ApiResponse<Void> response = ApiResponse.error(
                "NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatusException(
            ResponseStatusException ex, HttpServletRequest request) {

        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();
        ApiResponse<Void> response = ApiResponse.error(status.name(), message);
        return ResponseEntity.status(status).body(response);
    }


    // ========================================
    // GENERIC EXCEPTION
    // ========================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(
            Exception ex, HttpServletRequest request) {

        log.error("Unhandled exception occurred", ex);

        ApiResponse<Void> response = ApiResponse.error(
                ErrorConstants.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please contact support."
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotificationNotFound(
            NotificationNotFoundException ex, HttpServletRequest request) {

        log.error("NotificationNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                "NOTIFICATION_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handlePaymentNotFound(
            PaymentNotFoundException ex, HttpServletRequest request) {

        log.error("PaymentNotFoundException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                "PAYMENT_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(PaymentException.class)
    public ResponseEntity<ApiResponse<Void>> handlePaymentException(
            PaymentException ex, HttpServletRequest request) {

        log.error("PaymentException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                "PAYMENT_ERROR",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(StripeException.class)
    public ResponseEntity<ApiResponse<Void>> handleStripeException(
            StripeException ex, HttpServletRequest request) {

        log.error("StripeException: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.error(
                "STRIPE_ERROR",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}

