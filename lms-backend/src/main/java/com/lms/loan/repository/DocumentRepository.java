package com.lms.loan.repository;

import com.lms.loan.entity.Documents;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends MongoRepository<Documents, String> {

    // Find by customer
    List<Documents> findByCustomerIdAndDeletedFalseOrderByUploadedAtDesc(String customerId);

    Page<Documents> findByCustomerIdAndDeletedFalseOrderByUploadedAtDesc(
            String customerId, Pageable pageable);

    // Find by entity
    List<Documents> findByEntityTypeAndEntityIdAndDeletedFalseOrderByUploadedAtDesc(
            String entityType, String entityId);

    // Find by type
    List<Documents> findByCustomerIdAndDocumentTypeAndDeletedFalse(
            String customerId, DocumentType documentType);

    // Find by status
    List<Documents> findByStatusAndDeletedFalseOrderByUploadedAtDesc(DocumentStatus status);

    Page<Documents> findByStatusAndDeletedFalseOrderByUploadedAtDesc(
            DocumentStatus status, Pageable pageable);

    // Find latest version
    Optional<Documents> findByCustomerIdAndDocumentTypeAndIsLatestTrueAndDeletedFalse(
            String customerId, DocumentType documentType);

    // Count by status
    long countByCustomerIdAndStatusAndDeletedFalse(String customerId, DocumentStatus status);

    // Find expired documents
    List<Documents> findByExpiryDateBeforeAndStatusNotAndDeletedFalse(
            LocalDate date, DocumentStatus status);
}