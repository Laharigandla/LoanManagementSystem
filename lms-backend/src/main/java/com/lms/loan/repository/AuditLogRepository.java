package com.lms.loan.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.lms.loan.entity.AuditLog;

@Repository
public interface AuditLogRepository extends MongoRepository<AuditLog, String> {

    /**
     * Find all audit logs for a specific entity
     */
    List<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampDesc(
            String entityType, String entityId);

    /**
     * Find all actions performed by a user
     */
    Page<AuditLog> findByPerformedByOrderByTimestampDesc(
            String performedBy, Pageable pageable);

    /**
     * Find all logs for a specific action type
     */
    Page<AuditLog> findByActionOrderByTimestampDesc(
            String action, Pageable pageable);

    /**
     * Find logs within a time range
     */
    List<AuditLog> findByTimestampBetweenOrderByTimestampDesc(
            Instant startTime, Instant endTime);

    /**
     * Find all logs for a customer (across all entities)
     */
    Page<AuditLog> findByCustomerIdOrderByTimestampDesc(
            String customerId, Pageable pageable);

    /**
     * Find all logs for a loan (across disbursements, transactions, etc.)
     */
    Page<AuditLog> findByLoanIdOrderByTimestampDesc(
            String loanId, Pageable pageable);

    /**
     * Find logs by entity type
     */
    Page<AuditLog> findByEntityTypeOrderByTimestampDesc(
            String entityType, Pageable pageable);

    /**
     * Find logs by request ID (entire flow)
     */
    List<AuditLog> findByRequestIdOrderByTimestampAsc(String requestId);

    Page<AuditLog> findByRequestIdOrderByTimestampAsc(String requestId, Pageable pageable);

    Page<AuditLog> findByTimestampBetweenOrderByTimestampDesc(
            Instant startTime, Instant endTime, Pageable pageable);
}
