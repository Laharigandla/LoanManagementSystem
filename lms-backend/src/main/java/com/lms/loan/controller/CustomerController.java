package com.lms.loan.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.dto.request.CustomerCreateRequest;
import com.lms.loan.dto.request.CustomerUpdateRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.CustomerResponse;
import com.lms.loan.service.CustomerService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for customer management
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Validated
@Slf4j
public class CustomerController {

    private final CustomerService customerService;

    /**
     * Create a new customer
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CustomerResponse> createCustomer(
            @Valid @RequestBody CustomerCreateRequest request) {

        log.info("Creating customer with email: {}", request.getEmail());

        CustomerResponse response = customerService.createCustomer(request);
        return ApiResponse.success(response, "Customer created successfully");
    }

    /**
     * Get all customers
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CustomerResponse>> getAllCustomers() {
        log.debug("Fetching all customers");

        List<CustomerResponse> responses = customerService.getAllCustomers();
        return ApiResponse.success(responses);
    }

    /**
     * Get customer by ID
     */
    @GetMapping("/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<CustomerResponse> getCustomerById(
            @PathVariable @NotBlank(message = "Customer ID must not be blank") String customerId) {

        log.debug("Fetching customer: {}", customerId);

        CustomerResponse response = customerService.getCustomerById(customerId);
        return ApiResponse.success(response);
    }

    @PutMapping("/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<CustomerResponse> updateCustomer(
            @PathVariable String customerId,
            @Valid @RequestBody CustomerUpdateRequest request) {
        String actor = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication() != null
                ? org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName()
                : "SYSTEM";

        CustomerResponse response = customerService.updateCustomer(customerId, request, actor);
        return ApiResponse.success(response, "Customer profile updated successfully");
    }
    //resolved1
}
