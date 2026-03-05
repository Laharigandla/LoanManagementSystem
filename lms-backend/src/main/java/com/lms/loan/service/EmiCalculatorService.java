package com.lms.loan.service;

import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.dto.response.EmiCalculateResponse;

public interface EmiCalculatorService {

    EmiCalculateResponse calculateEmi(
            LoanStatusUpdateRequest.EmiCalculateRequest request);
}
