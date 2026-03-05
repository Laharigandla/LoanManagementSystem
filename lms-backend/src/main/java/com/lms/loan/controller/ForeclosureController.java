package com.lms.loan.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lms.loan.constant.AuditConstants;
import com.lms.loan.dto.request.ForeclosureRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.ForeclosureResponse;
import com.lms.loan.service.ForeclosureService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/foreclosures")
@RequiredArgsConstructor
public class ForeclosureController {

    private final ForeclosureService foreclosureService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ForeclosureResponse> forecloseLoan(@Valid @RequestBody ForeclosureRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null ? authentication.getName() : AuditConstants.SYSTEM_USER;
        ForeclosureResponse response = foreclosureService.forecloseLoan(request, actor);
        return ApiResponse.success(response, "Loan foreclosed successfully");
    }

    @GetMapping("/{foreclosureId}")
    public ApiResponse<ForeclosureResponse> getById(@PathVariable String foreclosureId) {
        return ApiResponse.success(foreclosureService.getById(foreclosureId));
    }

    @GetMapping("/loan/{loanId}")
    public ApiResponse<List<ForeclosureResponse>> getByLoanId(@PathVariable String loanId) {
        return ApiResponse.success(foreclosureService.getByLoanId(loanId));
    }
}
