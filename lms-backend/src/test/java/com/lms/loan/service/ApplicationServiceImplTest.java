package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.config.LoanInterestConfig;
import com.lms.loan.dto.request.ApplicationCreateRequest;
import com.lms.loan.dto.request.ApplicationReviewRequest;
import com.lms.loan.dto.request.LoanCreateRequest;
import com.lms.loan.dto.response.ApplicationResponse;
import com.lms.loan.dto.response.LoanResponse;
import com.lms.loan.entity.Application;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.Kyc;
import com.lms.loan.enum_.ApplicationStatus;
import com.lms.loan.enum_.KycStatus;
import com.lms.loan.enum_.LoanPurpose;
import com.lms.loan.enum_.LoanType;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.exception.DuplicateApplicationException;
import com.lms.loan.repository.ApplicationRepository;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.KycRepository;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceImplTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private KycRepository kycRepository;
    @Mock
    private LoanService loanService;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private LoanInterestConfig loanInterestConfig;

    @InjectMocks
    private ApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "minApprovalPercentage", 80);
        ReflectionTestUtils.setField(service, "maxApprovalPercentage", 100);
        ReflectionTestUtils.setField(service, "minimumLoanAmount", new BigDecimal("10000"));
        ReflectionTestUtils.setField(service, "maximumLoanAmount", new BigDecimal("10000000"));
    }

    @Test
    void createApplication_success() {
        ApplicationCreateRequest request = baseCreateRequest();
        Customer customer = Customer.builder().customerId("C1").name("John").build();
        Kyc kyc = Kyc.builder().kycId("K1").customerId("C1").status(KycStatus.APPROVED).build();

        when(customerRepository.findById("C1")).thenReturn(Optional.of(customer));
        when(kycRepository.findByCustomerId("C1")).thenReturn(java.util.List.of(kyc));
        when(applicationRepository.existsByCustomerIdAndStatus("C1", ApplicationStatus.PENDING)).thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId("APP1");
            return a;
        });

        ApplicationResponse response = service.createApplication(request, "user1");

        assertNotNull(response);
        assertEquals("APP1", response.getId());
        assertEquals(ApplicationStatus.PENDING, response.getStatus());
        verify(auditService).logCreation(eq("APPLICATION"), eq("APP1"), any(Application.class), eq("user1"), eq("CUSTOMER"));
        verify(notificationService).createNotification(eq(NotificationType.APPLICATION_SUBMITTED), eq("C1"), any(Map.class));
    }

    @Test
    void createApplication_duplicatePending_throwsException() {
        ApplicationCreateRequest request = baseCreateRequest();
        Customer customer = Customer.builder().customerId("C1").name("John").build();
        Kyc kyc = Kyc.builder().kycId("K1").customerId("C1").status(KycStatus.APPROVED).build();

        when(customerRepository.findById("C1")).thenReturn(Optional.of(customer));
        when(kycRepository.findByCustomerId("C1")).thenReturn(java.util.List.of(kyc));
        when(applicationRepository.existsByCustomerIdAndStatus("C1", ApplicationStatus.PENDING)).thenReturn(true);

        assertThrows(DuplicateApplicationException.class, () -> service.createApplication(request, "user1"));
    }

    @Test
    void review_approved_createsLoanAndUpdatesApplication() {
        Application app = Application.builder()
                .id("APP1")
                .customerId("C1")
                .customerName("John")
                .requestedAmount(new BigDecimal("200000"))
                .purpose(LoanPurpose.HOME_LOAN)
                .status(ApplicationStatus.PENDING)
                .accountHolderName("John")
                .accountNumber("123456789012")
                .ifscCode("HDFC0001234")
                .bankName("HDFC")
                .branchName("Pune")
                .build();

        ApplicationReviewRequest request = ApplicationReviewRequest.builder()
                .status(ApplicationStatus.APPROVED)
                .approvedAmount(new BigDecimal("180000"))
                .approvedTenure(24)
                .remarks("ok")
                .build();

        when(applicationRepository.findById("APP1")).thenReturn(Optional.of(app));
        when(loanInterestConfig.getInterestRate(LoanType.HOME_LOAN)).thenReturn(new BigDecimal("9.5"));
        when(loanService.createLoan(any(LoanCreateRequest.class), eq("admin")))
                .thenReturn(LoanResponse.builder().loanId("L1").build());
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationResponse response = service.review("APP1", request, "admin");

        assertEquals(ApplicationStatus.APPROVED, response.getStatus());
        assertEquals("L1", response.getLoanId());
        assertEquals(LocalDate.now(), response.getReviewedDate());
        verify(notificationService).createNotification(eq(NotificationType.APPLICATION_APPROVED), eq("C1"), any(Map.class));
        verify(auditService).logApplicationReview(eq("APP1"), eq("APPROVED"), eq("ok"), eq("admin"), eq("C1"), eq("L1"));
    }

    private ApplicationCreateRequest baseCreateRequest() {
        ApplicationCreateRequest request = new ApplicationCreateRequest();
        request.setCustomerId("C1");
        request.setCustomerName("John");
        request.setCustomerEmail("john@example.com");
        request.setCustomerPhone("9876543210");
        request.setRequestedAmount(new BigDecimal("200000"));
        request.setRequestedTenure(24);
        request.setPurpose(LoanPurpose.HOME_LOAN);
        request.setPurposeDescription("home");
        request.setMonthlyIncome(new BigDecimal("90000"));
        request.setEmploymentType("SALARIED");
        request.setEmployerName("ABC");
        request.setCreditScore(780);
        request.setAccountHolderName("John");
        request.setAccountNumber("123456789012");
        request.setIfscCode("HDFC0001234");
        request.setBankName("HDFC");
        request.setBranchName("Pune");
        return request;
    }
}
