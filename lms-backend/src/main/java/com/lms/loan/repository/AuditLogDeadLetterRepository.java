package com.lms.loan.repository;

import com.lms.loan.entity.AuditLogDeadLetter;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AuditLogDeadLetterRepository extends MongoRepository<AuditLogDeadLetter, String> {

    List<AuditLogDeadLetter> findTop100ByResolvedFalseAndNextRetryAtBeforeOrderByCreatedAtAsc(Instant now);
}
