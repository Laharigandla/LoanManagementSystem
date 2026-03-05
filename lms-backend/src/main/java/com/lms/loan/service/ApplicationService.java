package com.lms.loan.service;
//resolved
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.lms.loan.dto.ApplicationStatistics;
import com.lms.loan.dto.request.ApplicationCreateRequest;
import com.lms.loan.dto.request.ApplicationReviewRequest;
import com.lms.loan.dto.response.ApplicationResponse;

public interface ApplicationService {

    ApplicationResponse createApplication(ApplicationCreateRequest req, String user);

    ApplicationResponse getById(String id);

    List<ApplicationResponse> getAll();

    Page<ApplicationResponse> getAllPaginated(Pageable pageable);

    List<ApplicationResponse> getByCustomerId(String customerId);

    ApplicationResponse review(String id, ApplicationReviewRequest req, String admin);

    ApplicationStatistics getStatistics();
}