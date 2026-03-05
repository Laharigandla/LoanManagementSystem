package com.lms.loan.repository;

import com.lms.loan.entity.AuditLogArchive;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogArchiveRepository extends MongoRepository<AuditLogArchive, String> {
}
