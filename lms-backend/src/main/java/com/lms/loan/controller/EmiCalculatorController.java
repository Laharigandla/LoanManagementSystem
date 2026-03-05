package com.lms.loan.controller;

import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.dto.response.EmiCalculateResponse;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.service.EmiCalculatorService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/emi")
@RequiredArgsConstructor
public class EmiCalculatorController {

    private final EmiCalculatorService emiCalculatorService;

    /**
     * Calculate EMI for given loan details
     */
    @PostMapping("/calculate")
    public ResponseEntity<ApiResponse<EmiCalculateResponse>> calculateEmi(
            @Valid @RequestBody LoanStatusUpdateRequest.EmiCalculateRequest request) {

        EmiCalculateResponse emiResponse =
                emiCalculatorService.calculateEmi(request);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.success(emiResponse));
    }

    /**
     * Optional alias endpoint
     */
    @PostMapping("/preview")
    public ResponseEntity<ApiResponse<EmiCalculateResponse>> previewEmi(
            @Valid @RequestBody LoanStatusUpdateRequest.EmiCalculateRequest request) {

        EmiCalculateResponse emiResponse =
                emiCalculatorService.calculateEmi(request);

        return ResponseEntity.ok(ApiResponse.success(emiResponse));
    }
}
