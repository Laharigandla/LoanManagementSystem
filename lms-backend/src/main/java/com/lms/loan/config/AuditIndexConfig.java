package com.lms.loan.config;

import com.lms.loan.entity.AuditLog;
import com.lms.loan.entity.AuditLogArchive;
import com.lms.loan.entity.AuditLogDeadLetter;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.data.mongodb.core.index.IndexOperations;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class AuditIndexConfig {

    private final MongoTemplate mongoTemplate;

    @Value("${audit.retention.days:365}")
    private long retentionDays;

    @Value("${audit.archive.retention.days:1825}")
    private long archiveRetentionDays;

    @PostConstruct
    public void ensureIndexes() {
        IndexOperations auditOps = mongoTemplate.indexOps(AuditLog.class);
        ensureIndex(auditOps, new Index().on("entityType", Sort.Direction.ASC)
                .on("entityId", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC)
                .named("entity_ref_idx"), "entity_ref_idx");
        ensureIndex(auditOps, new Index().on("performedBy", Sort.Direction.ASC)
                .on("action", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC)
                .named("user_action_idx"), "user_action_idx");
        ensureIndex(auditOps, new Index().on("customerId", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC)
                .named("customer_time_idx"), "customer_time_idx");
        ensureIndex(auditOps, new Index().on("loanId", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC)
                .named("loan_time_idx"), "loan_time_idx");
        ensureIndex(auditOps, new Index().on("requestId", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.ASC)
                .named("request_time_idx"), "request_time_idx");
        ensureIndex(auditOps, new Index().on("performedByRole", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC)
                .named("role_time_idx"), "role_time_idx");
        ensureIndex(auditOps, new Index().on("action", Sort.Direction.ASC)
                .on("timestamp", Sort.Direction.DESC)
                .named("action_time_idx"), "action_time_idx");

        // Handles legacy non-TTL timestamp index conflicts by reconciling before create.
        ensureSingleFieldTtlIndex(auditOps, "timestamp", retentionDays, "audit_ttl_idx");

        IndexOperations deadLetterOps = mongoTemplate.indexOps(AuditLogDeadLetter.class);
        ensureIndex(deadLetterOps, new Index().on("resolved", Sort.Direction.ASC)
                .on("nextRetryAt", Sort.Direction.ASC)
                .named("dead_letter_retry_idx"), "dead_letter_retry_idx");

        IndexOperations archiveOps = mongoTemplate.indexOps(AuditLogArchive.class);
        ensureIndex(archiveOps, new Index().on("originalTimestamp", Sort.Direction.ASC)
                .named("archive_original_ts_idx"), "archive_original_ts_idx");
        ensureSingleFieldTtlIndex(archiveOps, "archivedAt", archiveRetentionDays, "archive_ttl_idx");

        log.info("Audit indexes ensured. retentionDays={}, archiveRetentionDays={}", retentionDays, archiveRetentionDays);
    }

    private void ensureIndex(IndexOperations ops, Index index, String indexName) {
        try {
            ops.ensureIndex(index);
        } catch (Exception ex) {
            log.warn("Index ensure skipped for {} due to: {}", indexName, ex.getMessage());
        }
    }

    private void ensureSingleFieldTtlIndex(IndexOperations ops, String fieldName, long ttlDays, String desiredName) {
        Duration desiredTtl = Duration.ofDays(ttlDays);
        List<IndexInfo> existingIndexes = ops.getIndexInfo();

        for (IndexInfo info : existingIndexes) {
            if (!isSingleFieldIndex(info, fieldName)) {
                continue;
            }
            boolean ttlMatches = info.getExpireAfter().map(desiredTtl::equals).orElse(false);
            boolean nameMatches = desiredName.equals(info.getName());

            // Already exactly what we need.
            if (ttlMatches && nameMatches) {
                return;
            }

            // Reconcile conflicting legacy index (for example old "timestamp" without TTL).
            try {
                if (!"_id_".equals(info.getName())) {
                    ops.dropIndex(info.getName());
                    log.warn("Dropped conflicting index '{}' on '{}' before creating '{}'", info.getName(), fieldName, desiredName);
                }
            } catch (Exception ex) {
                log.warn("Could not drop conflicting index '{}' on '{}': {}", info.getName(), fieldName, ex.getMessage());
            }
        }

        ensureIndex(ops, new Index().on(fieldName, Sort.Direction.ASC)
                .expire(ttlDays, TimeUnit.DAYS)
                .named(desiredName), desiredName);
    }

    private boolean isSingleFieldIndex(IndexInfo info, String fieldName) {
        return info.getIndexFields().size() == 1
                && fieldName.equals(info.getIndexFields().get(0).getKey());
    }
}
