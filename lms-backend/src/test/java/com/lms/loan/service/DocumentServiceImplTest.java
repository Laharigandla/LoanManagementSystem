package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.entity.Documents;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import com.lms.loan.exception.DocumentNotFoundException;
import com.lms.loan.exception.InvalidDocumentException;
import com.lms.loan.integration.storage.LocalStorageService;
import com.lms.loan.repository.DocumentRepository;
import com.lms.loan.repository.KycRepository;
import com.lms.loan.security.DocumentAccessValidator;

@ExtendWith(MockitoExtension.class)
class DocumentServiceImplTest {

    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private LocalStorageService storageService;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private DocumentAccessValidator accessValidator;
    @Mock
    private KycRepository kycRepository;

    @InjectMocks
    private DocumentServiceImpl service;

    @Test
    void getDocumentById_deleted_throwsException() {
        Documents document = Documents.builder()
                .documentId("D1")
                .customerId("C1")
                .documentType(DocumentType.PAN_CARD)
                .status(DocumentStatus.UPLOADED)
                .deleted(true)
                .build();
        when(documentRepository.findById("D1")).thenReturn(Optional.of(document));

        assertThrows(DocumentNotFoundException.class, () -> service.getDocumentById("D1", "C1", "CUSTOMER"));
    }

    @Test
    void verifyDocument_alreadyVerified_throwsException() {
        Documents document = Documents.builder()
                .documentId("D1")
                .customerId("C1")
                .documentType(DocumentType.PAN_CARD)
                .status(DocumentStatus.VERIFIED)
                .deleted(false)
                .build();
        when(documentRepository.findById("D1")).thenReturn(Optional.of(document));

        com.lms.loan.dto.request.DocumentVerificationRequest request = new com.lms.loan.dto.request.DocumentVerificationRequest();
        request.setStatus(DocumentStatus.VERIFIED);

        assertThrows(InvalidDocumentException.class, () -> service.verifyDocument("D1", request, "admin"));
    }

    @Test
    void deleteDocument_softDeletesAndAudits() {
        Documents document = Documents.builder()
                .documentId("D1")
                .customerId("C1")
                .documentType(DocumentType.PAN_CARD)
                .status(DocumentStatus.UPLOADED)
                .deleted(false)
                .build();
        when(documentRepository.findById("D1")).thenReturn(Optional.of(document));

        service.deleteDocument("D1", "C1", "CUSTOMER");

        assertEquals(true, document.getDeleted());
        verify(documentRepository).save(document);
        verify(auditService).logDeletion(
                org.mockito.ArgumentMatchers.eq("DOCUMENT"),
                org.mockito.ArgumentMatchers.eq("D1"),
                org.mockito.ArgumentMatchers.any(Documents.class),
                org.mockito.ArgumentMatchers.eq("C1"),
                org.mockito.ArgumentMatchers.eq("CUSTOMER"),
                org.mockito.ArgumentMatchers.eq("Document deleted"));
    }
}
