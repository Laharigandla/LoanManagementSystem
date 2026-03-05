package com.lms.loan.service;

import com.lms.loan.dto.request.HomeLoanApplicationRequest;
import com.lms.loan.dto.request.PersonalLoanApplicationRequest;
import com.lms.loan.dto.request.VehicleLoanApplicationRequest;
import com.lms.loan.dto.response.ApplicationResponse;

public interface LoanFormApplicationService {

    ApplicationResponse applyHomeLoan(HomeLoanApplicationRequest request, String actorCustomerId, boolean isAdmin);

    ApplicationResponse applyPersonalLoan(PersonalLoanApplicationRequest request, String actorCustomerId, boolean isAdmin);

    ApplicationResponse applyVehicleLoan(VehicleLoanApplicationRequest request, String actorCustomerId, boolean isAdmin);
}
