package com.lms.loan.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

import com.lms.loan.dto.request.CustomerCreateRequest;
import com.lms.loan.dto.request.CustomerUpdateRequest;
import com.lms.loan.dto.response.CustomerResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.enum_.CustomerStatus;
import com.lms.loan.exception.CustomerNotFoundException;
import com.lms.loan.exception.DuplicateCustomerException;
import com.lms.loan.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
//resolved
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final AuditService auditService;


    @Override
    public CustomerResponse createCustomer(CustomerCreateRequest request) {
        log.info("Creating customer with email: {}", request.getEmail());

        // Check for duplicate email
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateCustomerException(request.getEmail());
        }

        Customer customer = Customer.builder()
                .name(request.getName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .status(CustomerStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();

        Customer savedCustomer = customerRepository.save(customer);
        log.info("Customer created with ID: {}", savedCustomer.getCustomerId());

        auditService.logCreation(
                "CUSTOMER",
                savedCustomer.getCustomerId(),
                savedCustomer,
                "SYSTEM",
                "ADMIN"
        );

        return mapToResponse(savedCustomer);
    }

    @Override
    public List<CustomerResponse> getAllCustomers() {
        log.debug("Fetching all customers");

        return customerRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public CustomerResponse getCustomerById(String customerId) {
        log.debug("Fetching customer by ID: {}", customerId);

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        return mapToResponse(customer);
    }

    @Override
    public CustomerResponse updateCustomer(String customerId, CustomerUpdateRequest request, String updatedBy) {
        log.info("Updating customer profile: {}", customerId);

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        Customer oldCustomer = Customer.builder()
                .customerId(customer.getCustomerId())
                .name(customer.getName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .build();

        customer.setName(request.getName().trim());
        customer.setPhone(request.getPhone().trim());
        customer.setPhoneNumber(request.getPhone().trim());
        customer.setAddress(request.getAddress().trim());
        customer.setUpdatedAt(Instant.now());

        Customer saved = customerRepository.save(customer);

        auditService.logUpdate(
                "CUSTOMER",
                saved.getCustomerId(),
                oldCustomer,
                saved,
                updatedBy,
                "CUSTOMER"
        );

        return mapToResponse(saved);
    }

    private CustomerResponse mapToResponse(Customer customer) {
        return CustomerResponse.builder()
                .customerId(customer.getCustomerId())
                .name(customer.getName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .status(customer.getStatus())
                .createdAt(customer.getCreatedAt())
                .build();
    }
}
