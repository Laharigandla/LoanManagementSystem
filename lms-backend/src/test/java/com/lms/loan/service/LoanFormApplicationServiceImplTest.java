package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.dto.request.HomeLoanApplicationRequest;
import com.lms.loan.dto.response.ApplicationResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class LoanFormApplicationServiceImplTest {

    @Mock
    private ApplicationService applicationService;
    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private LoanFormApplicationServiceImpl service;

    @Test
    void applyHomeLoan_success() {
        HomeLoanApplicationRequest req = HomeLoanApplicationRequest.builder()
                .customerId("C1")
                .requestedAmount(new BigDecimal("2000000"))
                .requestedTenure(240)
                .monthlyIncome(new BigDecimal("100000"))
                .employmentType("SALARIED")
                .employerName("ABC")
                .creditScore(790)
                .accountHolderName("John")
                .accountNumber("123456789012")
                .ifscCode("HDFC0001234")
                .bankName("HDFC")
                .branchName("Pune")
                .propertyType("FLAT")
                .propertyCity("Pune")
                .propertyValue(new BigDecimal("3000000"))
                .downPayment(new BigDecimal("1000000"))
                .purposeDescription("first home")
                .build();

        Customer customer = Customer.builder()
                .customerId("C1")
                .name("John")
                .email("john@example.com")
                .phone("9876543210")
                .build();
        when(customerRepository.findById("C1")).thenReturn(Optional.of(customer));
        when(applicationService.createApplication(any(), eq("C1")))
                .thenReturn(ApplicationResponse.builder().id("APP1").customerId("C1").productDetails(Map.of("product", "HOME_LOAN")).build());

        ApplicationResponse response = service.applyHomeLoan(req, "C1", false);

        assertNotNull(response);
        assertEquals("APP1", response.getId());
        verify(applicationService).createApplication(any(), eq("C1"));
    }
}
