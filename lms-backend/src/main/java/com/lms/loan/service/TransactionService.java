package com.lms.loan.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.lms.loan.dto.request.ManualSettlementRequest;
import com.lms.loan.dto.request.SuspiciousFlagRequest;
import com.lms.loan.dto.request.TransactionCreateRequest;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.dto.response.TransactionResponse;

public interface TransactionService {

    TransactionResponse processPayment(
            TransactionCreateRequest request,
            String createdBy,
            String idempotencyKey,
            boolean adminUser);

    TransactionResponse getTransactionById(String transactionId, String actor, boolean adminUser);

    List<TransactionResponse> getTransactionsByLoanId(String loanId, String actor, boolean adminUser);

    List<TransactionResponse> getTransactionsByScheduleId(String scheduleId, String actor, boolean adminUser);

    Page<TransactionResponse> getAllTransactions(Pageable pageable, String actor, boolean adminUser);

    TransactionResponse retryTransaction(String transactionId, String retriedBy, boolean adminUser);

    RepaymentScheduleResponse markManualSettlement(String scheduleId, ManualSettlementRequest request, String admin);

    TransactionResponse flagSuspiciousActivity(String transactionId, SuspiciousFlagRequest request, String admin);
}
