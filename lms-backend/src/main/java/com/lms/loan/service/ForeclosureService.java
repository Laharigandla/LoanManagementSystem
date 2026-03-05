package com.lms.loan.service;

import java.util.List;

import com.lms.loan.dto.request.ForeclosureRequest;
import com.lms.loan.dto.response.ForeclosureResponse;

public interface ForeclosureService {

    ForeclosureResponse forecloseLoan(ForeclosureRequest request, String actor);

    ForeclosureResponse getById(String foreclosureId);

    List<ForeclosureResponse> getByLoanId(String loanId);
}
