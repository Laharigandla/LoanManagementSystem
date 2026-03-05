package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.lms.loan.dto.request.KycCreateRequest;
import com.lms.loan.dto.request.KycStatusUpdateRequest;
import com.lms.loan.dto.response.KycResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.Kyc;
import com.lms.loan.enum_.KycDocumentType;
import com.lms.loan.enum_.KycStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.KycRepository;
import com.lms.loan.security.encryption.FieldEncryptionService;

@ExtendWith(MockitoExtension.class)
class KycServiceImplTest {

    @Mock
    private KycRepository kycRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private FieldEncryptionService encryptionService;

    @InjectMocks
    private KycServiceImpl service;

    @Test
    void createKyc_success() {
        KycCreateRequest request = new KycCreateRequest();
        request.setCustomerId("C1");
        request.setDocumentType(KycDocumentType.PAN);
        request.setDocumentNumber("ABCDE1234F");

        Customer customer = Customer.builder().customerId("C1").name("John").build();
        when(customerRepository.findById("C1")).thenReturn(Optional.of(customer));
        when(kycRepository.findByCustomerId("C1")).thenReturn(List.of());
        when(encryptionService.encrypt("ABCDE1234F")).thenReturn("enc");
        when(encryptionService.decrypt("enc")).thenReturn("ABCDE1234F");
        when(kycRepository.save(any(Kyc.class))).thenAnswer(inv -> {
            Kyc k = inv.getArgument(0);
            k.setKycId("K1");
            return k;
        });

        KycResponse response = service.createKyc(request);

        assertNotNull(response);
        assertEquals("K1", response.getKycId());
        assertEquals(KycStatus.SUBMITTED, response.getStatus());
        verify(notificationService).createNotification(eq(NotificationType.KYC_SUBMITTED), eq("C1"), any(Map.class));
    }

    @Test
    void getKycById_nonOwner_throwsAccessDenied() {
        Kyc kyc = Kyc.builder().kycId("K1").customerId("C1").status(KycStatus.SUBMITTED).documentNumber("enc").build();
        when(kycRepository.findById("K1")).thenReturn(Optional.of(kyc));

        assertThrows(AccessDeniedException.class, () -> service.getKycById("K1", "C2", false));
    }

    @Test
    void updateKycStatus_approved_sendsNotification() {
        Kyc kyc = Kyc.builder()
                .kycId("K1")
                .customerId("C1")
                .documentType(KycDocumentType.PAN)
                .documentNumber("enc")
                .status(KycStatus.SUBMITTED)
                .build();
        KycStatusUpdateRequest request = new KycStatusUpdateRequest();
        request.setStatus(KycStatus.APPROVED);

        when(kycRepository.findById("K1")).thenReturn(Optional.of(kyc));
        when(kycRepository.save(any(Kyc.class))).thenAnswer(inv -> inv.getArgument(0));
        when(customerRepository.findById("C1")).thenReturn(Optional.of(Customer.builder().customerId("C1").name("John").build()));
        when(encryptionService.decrypt("enc")).thenReturn("ABCDE1234F");

        KycResponse response = service.updateKycStatus("K1", request);

        assertEquals(KycStatus.APPROVED, response.getStatus());
        verify(notificationService).createNotification(eq(NotificationType.KYC_VERIFIED), eq("C1"), any(Map.class));
    }
}
