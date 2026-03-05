package com.lms.loan.service;
import java.util.List;

import com.lms.loan.dto.request.CustomerCreateRequest;
import com.lms.loan.dto.request.CustomerUpdateRequest;
import com.lms.loan.dto.response.CustomerResponse;
//resolved1
public interface CustomerService {

    CustomerResponse createCustomer(CustomerCreateRequest request);

    CustomerResponse getCustomerById(String customerId);
    List<CustomerResponse> getAllCustomers();
    CustomerResponse updateCustomer(String customerId, CustomerUpdateRequest request, String updatedBy);
}
