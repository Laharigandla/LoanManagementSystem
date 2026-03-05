package com.lms.loan.service;

import java.util.List;

import com.lms.loan.dto.response.LoanResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.lms.loan.dto.request.LoanCreateRequest;
import com.lms.loan.dto.request.LoanStatusUpdateRequest;
//resolved1
public interface LoanService {

    LoanResponse createLoan(LoanCreateRequest request, String createdBy); // ✅ Added createdBy

    List<LoanResponse> getAllLoans();

    Page<LoanResponse> getAllLoansPaginated(Pageable pageable); // ✅ ADDED

    LoanResponse getLoanById(String loanId);

    List<LoanResponse> getLoansByCustomerId(String customerId); // ✅ ADDED

    LoanResponse updateLoanStatus(String loanId, LoanStatusUpdateRequest request, String updatedBy); // ✅ Added updatedBy

    void deleteLoan(String loanId, String deletedBy); // ✅ Added deletedBy
}