package com.lms.loan.service;

import java.util.List;

import com.lms.loan.dto.request.DisbursementApprovalRequest;
import com.lms.loan.dto.request.DisbursementCreateRequest;
import com.lms.loan.dto.response.DisbursementResponse;
//resolved1
public interface DisbursementService {

    DisbursementResponse createDisbursement(DisbursementCreateRequest request, String createdBy);

    DisbursementResponse getDisbursementById(String disbursementId);

    DisbursementResponse getDisbursementByLoanId(String loanId);

    List<DisbursementResponse> getDisbursementsByCustomerId(String customerId);

    List<DisbursementResponse> getAllDisbursements();

    List<DisbursementResponse> getDisbursementsByStatus(String status);

    DisbursementResponse approveDisbursement(String disbursementId, DisbursementApprovalRequest request, String approvedBy);

    DisbursementResponse processDisbursement(String disbursementId, String processedBy);

    DisbursementResponse retryDisbursement(String disbursementId, String retriedBy);

    DisbursementResponse cancelDisbursement(String disbursementId, String cancelledBy, String reason);
}