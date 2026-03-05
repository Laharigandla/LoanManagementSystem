package com.lms.loan.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lms.loan.audit.AuditRequestContext;
import com.lms.loan.constant.AuditConstants;
import com.lms.loan.dto.response.AuditExportResponse;
import com.lms.loan.dto.response.AuditSearchResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.entity.AuditLog;
import com.lms.loan.entity.AuditLogArchive;
import com.lms.loan.entity.AuditLogDeadLetter;
import com.lms.loan.entity.Customer;
import com.lms.loan.repository.AuditLogArchiveRepository;
import com.lms.loan.repository.AuditLogDeadLetterRepository;
import com.lms.loan.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private static final Set<String> SENSITIVE_FIELDS = Set.of(
            "password", "accountnumber", "ifsccode", "documentnumber", "token", "refreshtoken",
            "secret", "clientsecret", "authorization", "otp", "totp", "totpcode", "cvv", "cardnumber"
    );

    private final AuditLogRepository auditLogRepository;
    private final AuditLogDeadLetterRepository deadLetterRepository;
    private final AuditLogArchiveRepository archiveRepository;
    private final ObjectMapper objectMapper;
    private final MongoTemplate mongoTemplate;

    @Value("${audit.dead-letter.max-retries:5}")
    private int maxDeadLetterRetries;
    @Value("${audit.dead-letter.retry-delay-ms:30000}")
    private long deadLetterRetryDelayMs;
    @Value("${audit.retention.days:365}")
    private long retentionDays;
    @Value("${audit.archive.batch-size:500}")
    private int archiveBatchSize;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logStateChange(String entityType, String entityId, String action,
                               String previousState, String newState,
                               String performedBy, String performedByRole) {
        AuditLog logEntry = baseLog(entityType, entityId, action, performedBy, performedByRole, null, null);
        logEntry.setPreviousState(previousState);
        logEntry.setNewState(newState);
        logEntry.setFieldChanges(computeFieldChanges(previousState, newState));
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAction(String entityType, String entityId, String action,
                          String description, String performedBy, String performedByRole) {
        AuditLog logEntry = baseLog(entityType, entityId, action, performedBy, performedByRole, null, null);
        logEntry.setActionDescription(description);
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logCreation(String entityType, String entityId, Object entity,
                            String performedBy, String performedByRole) {
        AuditLog logEntry = baseLog(entityType, entityId, AuditConstants.ACTION_CREATED, performedBy, performedByRole, null, null);
        logEntry.setActionDescription(normalizeEntityType(entityType) + " created");
        logEntry.setNewState(toJson(entity));
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logUpdate(String entityType, String entityId, Object oldEntity, Object newEntity,
                          String performedBy, String performedByRole) {
        AuditLog logEntry = baseLog(entityType, entityId, AuditConstants.ACTION_UPDATED, performedBy, performedByRole, null, null);
        logEntry.setActionDescription(normalizeEntityType(entityType) + " updated");
        logEntry.setPreviousState(toJson(oldEntity));
        logEntry.setNewState(toJson(newEntity));
        logEntry.setFieldChanges(computeFieldChanges(oldEntity, newEntity));
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logDeletion(String entityType, String entityId, Object entity,
                            String performedBy, String performedByRole, String reason) {
        AuditLog logEntry = baseLog(entityType, entityId, AuditConstants.ACTION_DELETED, performedBy, performedByRole, null, null);
        logEntry.setActionDescription(normalizeEntityType(entityType) + " deleted");
        logEntry.setPreviousState(toJson(entity));
        logEntry.setRemarks(reason);
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logKycVerification(String kycId, String customerId, String status,
                                   String performedBy, String remarks) {
        AuditLog logEntry = baseLog(AuditConstants.ENTITY_KYC, kycId, "KYC_" + status, performedBy, AuditConstants.ROLE_ADMIN, null, null);
        logEntry.setCustomerId(customerId);
        logEntry.setActionDescription("KYC " + status.toLowerCase(Locale.ROOT));
        logEntry.setNewState(status);
        logEntry.setRemarks(remarks);
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logApplicationReview(String applicationId, String status, String remarks, String reviewedBy,
                                     String customerId, String loanId) {
        AuditLog logEntry = baseLog(AuditConstants.ENTITY_APPLICATION, applicationId, "REVIEWED_" + status, reviewedBy, AuditConstants.ROLE_ADMIN, null, null);
        logEntry.setCustomerId(customerId);
        logEntry.setApplicationId(applicationId);
        logEntry.setLoanId(loanId);
        logEntry.setActionDescription("Application " + status.toLowerCase(Locale.ROOT));
        logEntry.setNewState(status);
        logEntry.setRemarks(remarks);
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logLoanStatusChange(String loanId, String customerId, String applicationId,
                                    String oldStatus, String newStatus,
                                    String performedBy, String remarks) {
        AuditLog logEntry = baseLog(AuditConstants.ENTITY_LOAN, loanId, "LOAN_" + newStatus, performedBy, AuditConstants.ROLE_SYSTEM, null, null);
        logEntry.setCustomerId(customerId);
        logEntry.setApplicationId(applicationId);
        logEntry.setLoanId(loanId);
        logEntry.setPreviousState(oldStatus);
        logEntry.setNewState(newStatus);
        logEntry.setFieldChanges(computeFieldChanges(oldStatus, newStatus));
        logEntry.setRemarks(remarks);
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logDisbursement(String disbursementId, String status, String loanId, String customerId,
                                String processedBy, String remarks) {
        AuditLog logEntry = baseLog(AuditConstants.ENTITY_DISBURSEMENT, disbursementId, "DISBURSEMENT_" + status, processedBy, AuditConstants.ROLE_SYSTEM, null, null);
        logEntry.setLoanId(loanId);
        logEntry.setCustomerId(customerId);
        logEntry.setDisbursementId(disbursementId);
        logEntry.setNewState(status);
        logEntry.setRemarks(remarks);
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logScheduleGeneration(String loanId, String customerId, int numberOfEmis, String generatedBy) {
        AuditLog logEntry = baseLog(AuditConstants.ENTITY_REPAYMENT_SCHEDULE, loanId, "SCHEDULE_GENERATED", generatedBy, AuditConstants.ROLE_SYSTEM, null, null);
        logEntry.setLoanId(loanId);
        logEntry.setCustomerId(customerId);
        logEntry.setActionDescription("Generated " + numberOfEmis + " EMI schedules for loan");
        saveSafely(logEntry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logTransaction(String transactionId, String status, String loanId, String scheduleId,
                               String amount, String performedBy) {
        AuditLog logEntry = baseLog(AuditConstants.ENTITY_TRANSACTION, transactionId, "PAYMENT_" + status, performedBy, AuditConstants.ROLE_CUSTOMER, null, null);
        logEntry.setLoanId(loanId);
        logEntry.setTransactionId(transactionId);
        logEntry.setActionDescription("Payment " + status.toLowerCase(Locale.ROOT) + " amount=" + amount);
        saveSafely(logEntry);
    }

    @Async("auditExecutor")
    public void logAction(String performedBy, String performedByRole, String action, String entityType, String entityId,
                          String description, String ipAddress, String deviceInfo, String requestId, String sessionId) {
        AuditLog logEntry = baseLog(entityType, entityId, action, performedBy, performedByRole, requestId, sessionId);
        logEntry.setActionDescription(description);
        logEntry.setIpAddress(ipAddress);
        logEntry.setUserAgent(deviceInfo);
        saveSafely(logEntry);
    }

    @Async("auditExecutor")
    public void logAction(String performedBy, String action, String entityType, String entityId,
                          String description, String ipAddress, String deviceInfo) {
        logAction(performedBy, resolveCurrentRole(), action, entityType, entityId, description, ipAddress, deviceInfo,
                AuditRequestContext.getRequestId(), AuditRequestContext.getSessionId());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logDatabaseChange(String entityType, String entityId, Object oldEntity, Object newEntity, String operation) {
        AuditLog logEntry = baseLog(entityType, entityId, operation, resolveCurrentActor(), resolveCurrentRole(), null, null);
        logEntry.setActionDescription("Database " + operation + " for " + normalizeEntityType(entityType));
        logEntry.setPreviousState(toJson(oldEntity));
        logEntry.setNewState(toJson(newEntity));
        logEntry.setFieldChanges(computeFieldChanges(oldEntity, newEntity));
        saveSafely(logEntry);
    }

    public List<AuditLog> getAuditTrail(String entityType, String entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampDesc(normalizeEntityType(entityType), entityId);
    }

    public Page<AuditLog> getUserActivity(String username, Pageable pageable) {
        return auditLogRepository.findByPerformedByOrderByTimestampDesc(username, pageable);
    }

    public Page<AuditLog> getCustomerAuditLogs(String customerId, Pageable pageable) {
        return auditLogRepository.findByCustomerIdOrderByTimestampDesc(customerId, pageable);
    }

    public Page<AuditLog> getLoanAuditLogs(String loanId, Pageable pageable) {
        return auditLogRepository.findByLoanIdOrderByTimestampDesc(loanId, pageable);
    }

    public Page<AuditLog> getLogsByAction(String action, Pageable pageable) {
        return auditLogRepository.findByActionOrderByTimestampDesc(action, pageable);
    }

    public Page<AuditLog> getLogsByRequestId(String requestId, Pageable pageable) {
        return auditLogRepository.findByRequestIdOrderByTimestampAsc(requestId, pageable);
    }

    public Page<AuditLog> getLogsByDateRange(Instant from, Instant to, Pageable pageable) {
        return auditLogRepository.findByTimestampBetweenOrderByTimestampDesc(from, to, pageable);
    }

    public AuditSearchResponse searchLogsWithSummary(Instant from, Instant to, String performedBy, String performedByRole,
                                                     String customerName, String entityType, String entityId, String action, String customerId,
                                                     String loanId, String requestId, String sessionId, String ipAddress,
                                                     String apiPath, boolean excludeApi, Pageable pageable) {
        Query query = buildQuery(from, to, performedBy, performedByRole, customerName, entityType, entityId, action,
                customerId, loanId, requestId, sessionId, ipAddress, apiPath, excludeApi);
        long total = mongoTemplate.count(Query.of(query).limit(-1).skip(-1), AuditLog.class);
        List<AuditLog> logs = mongoTemplate.find(Query.of(query).with(pageable), AuditLog.class);
        List<AuditLog> sample = mongoTemplate.find(Query.of(query).limit(10_000), AuditLog.class);
        Page<AuditLog> page = new PageImpl<>(logs, pageable, total);
        return AuditSearchResponse.builder()
                .logs(PageResponse.of(page))
                .countByRole(buildCounts(sample, AuditLog::getPerformedByRole))
                .countByActor(buildCounts(sample, AuditLog::getPerformedBy))
                .countByApi(buildCounts(sample, AuditLog::getEntityId))
                .countByAction(buildCounts(sample, AuditLog::getAction))
                .build();
    }

    public AuditExportResponse generateImmutableExportChecksum(Instant from, Instant to) {
        Query query = new Query(Criteria.where("timestamp").gte(from).lte(to))
                .with(Sort.by(Sort.Direction.ASC, "timestamp"));
        List<AuditLog> logs = mongoTemplate.find(query, AuditLog.class);
        String previousChecksum = loadLatestArchiveChecksum();
        String runningChecksum = previousChecksum;
        for (AuditLog logEntry : logs) {
            runningChecksum = sha256(runningChecksum + "|" + toJson(logEntry));
        }
        return AuditExportResponse.builder().records(logs.size()).previousChecksum(previousChecksum).checksum(runningChecksum).build();
    }

    @Scheduled(fixedDelayString = "${audit.dead-letter.retry-delay-ms:30000}")
    public void retryDeadLetters() {
        List<AuditLogDeadLetter> pending = deadLetterRepository.findTop100ByResolvedFalseAndNextRetryAtBeforeOrderByCreatedAtAsc(Instant.now());
        for (AuditLogDeadLetter deadLetter : pending) {
            try {
                auditLogRepository.save(deadLetter.getAuditLog());
                deadLetter.setResolved(true);
                deadLetter.setResolvedAt(Instant.now());
            } catch (Exception ex) {
                int retryCount = deadLetter.getRetryCount() + 1;
                deadLetter.setRetryCount(retryCount);
                deadLetter.setErrorMessage(ex.getMessage());
                if (retryCount >= maxDeadLetterRetries) {
                    deadLetter.setResolved(true);
                    deadLetter.setResolvedAt(Instant.now());
                } else {
                    deadLetter.setNextRetryAt(Instant.now().plusMillis(deadLetterRetryDelayMs * retryCount));
                }
            }
            deadLetter.setUpdatedAt(Instant.now());
            deadLetterRepository.save(deadLetter);
        }
    }

    @Scheduled(cron = "${audit.archive.cron:0 0 2 * * *}")
    public void archiveOldLogs() {
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        Query query = new Query(Criteria.where("timestamp").lt(cutoff))
                .with(Sort.by(Sort.Direction.ASC, "timestamp")).limit(archiveBatchSize);
        List<AuditLog> oldLogs = mongoTemplate.find(query, AuditLog.class);
        if (oldLogs.isEmpty()) {
            return;
        }
        String previous = loadLatestArchiveChecksum();
        List<AuditLogArchive> archives = new ArrayList<>();
        for (AuditLog oldLog : oldLogs) {
            String checksum = sha256(previous + "|" + toJson(oldLog));
            archives.add(AuditLogArchive.builder()
                    .auditLog(oldLog)
                    .archivedAt(Instant.now())
                    .originalTimestamp(oldLog.getTimestamp())
                    .previousChecksum(previous)
                    .checksum(checksum)
                    .build());
            previous = checksum;
        }
        archiveRepository.saveAll(archives);
        auditLogRepository.deleteAll(oldLogs);
    }

    private Query buildQuery(Instant from, Instant to, String performedBy, String performedByRole, String customerName, String entityType,
                             String entityId, String action, String customerId, String loanId, String requestId,
                             String sessionId, String ipAddress, String apiPath, boolean excludeApi) {
        List<Criteria> conditions = new ArrayList<>();
        if (from != null) conditions.add(Criteria.where("timestamp").gte(from));
        if (to != null) conditions.add(Criteria.where("timestamp").lte(to));
        if (performedBy != null && !performedBy.isBlank()) conditions.add(Criteria.where("performedBy").is(performedBy));
        if (performedByRole != null && !performedByRole.isBlank()) conditions.add(Criteria.where("performedByRole").is(normalizeRole(performedByRole)));
        if (entityType != null && !entityType.isBlank()) conditions.add(Criteria.where("entityType").is(normalizeEntityType(entityType)));
        if (entityId != null && !entityId.isBlank()) conditions.add(Criteria.where("entityId").is(entityId));
        if (action != null && !action.isBlank()) conditions.add(Criteria.where("action").is(action));
        if (customerName != null && !customerName.isBlank()) {
            List<String> customerIds = resolveCustomerIdsByName(customerName);
            if (customerIds.isEmpty()) {
                conditions.add(Criteria.where("customerId").is("__NO_MATCH__"));
            } else {
                conditions.add(Criteria.where("customerId").in(customerIds));
            }
        }
        if (customerId != null && !customerId.isBlank()) conditions.add(Criteria.where("customerId").is(customerId));
        if (loanId != null && !loanId.isBlank()) conditions.add(Criteria.where("loanId").is(loanId));
        if (requestId != null && !requestId.isBlank()) conditions.add(Criteria.where("requestId").is(requestId));
        if (sessionId != null && !sessionId.isBlank()) conditions.add(Criteria.where("sessionId").is(sessionId));
        if (ipAddress != null && !ipAddress.isBlank()) conditions.add(Criteria.where("ipAddress").is(ipAddress));
        if (apiPath != null && !apiPath.isBlank()) {
            conditions.add(new Criteria().andOperator(
                    Criteria.where("entityType").is(AuditConstants.ENTITY_API_REQUEST),
                    Criteria.where("entityId").regex("^" + java.util.regex.Pattern.quote(apiPath))
            ));
        }
        if (excludeApi) {
            conditions.add(Criteria.where("entityType").ne(AuditConstants.ENTITY_API_REQUEST));
        }
        Query query = new Query();
        if (!conditions.isEmpty()) query.addCriteria(new Criteria().andOperator(conditions.toArray(new Criteria[0])));
        return query;
    }

    private List<String> resolveCustomerIdsByName(String customerName) {
        String escaped = java.util.regex.Pattern.quote(customerName.trim());
        Query customerQuery = new Query(
                Criteria.where("name").regex(".*" + escaped + ".*", "i")
        );
        customerQuery.fields().include("customerId");
        customerQuery.limit(500);
        List<Customer> customers = mongoTemplate.find(customerQuery, Customer.class);
        ArrayList<String> ids = new ArrayList<>();
        for (Customer customer : customers) {
            if (customer != null && customer.getCustomerId() != null && !customer.getCustomerId().isBlank()) {
                ids.add(customer.getCustomerId());
            }
        }
        return ids;
    }

    private Map<String, Long> buildCounts(List<AuditLog> rows, Function<AuditLog, String> keyExtractor) {
        HashMap<String, Long> map = new HashMap<>();
        for (AuditLog row : rows) {
            String key = keyExtractor.apply(row);
            if (key == null || key.isBlank()) {
                continue;
            }
            map.put(key, map.getOrDefault(key, 0L) + 1L);
        }
        return map;
    }

    private AuditLog baseLog(String entityType, String entityId, String action, String performedBy, String performedByRole,
                             String requestId, String sessionId) {
        AuditLog logEntry = new AuditLog();
        String normalizedEntityType = normalizeEntityType(entityType);
        logEntry.setEntityType(normalizedEntityType);
        logEntry.setEntityId(entityId);
        logEntry.setAction(action);
        logEntry.setPerformedBy(performedBy);
        logEntry.setPerformedByRole(normalizeRole(performedByRole));
        logEntry.setTimestamp(Instant.now());
        logEntry.setRequestId(resolveRequestId(requestId));
        logEntry.setSessionId(resolveSessionId(sessionId));
        setRelatedEntityIds(logEntry, normalizedEntityType, entityId);
        return logEntry;
    }

    private void setRelatedEntityIds(AuditLog logEntry, String entityType, String entityId) {
        switch (entityType) {
            case AuditConstants.ENTITY_CUSTOMER -> logEntry.setCustomerId(entityId);
            case AuditConstants.ENTITY_APPLICATION -> logEntry.setApplicationId(entityId);
            case AuditConstants.ENTITY_LOAN -> logEntry.setLoanId(entityId);
            case AuditConstants.ENTITY_DISBURSEMENT -> logEntry.setDisbursementId(entityId);
            case AuditConstants.ENTITY_TRANSACTION -> logEntry.setTransactionId(entityId);
            default -> {}
        }
    }

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(sanitize(value, null));
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String computeFieldChanges(Object oldValue, Object newValue) {
        Map<String, Object> oldMap = toMap(oldValue);
        Map<String, Object> newMap = toMap(newValue);
        HashSet<String> keys = new HashSet<>();
        keys.addAll(oldMap.keySet());
        keys.addAll(newMap.keySet());
        HashMap<String, Map<String, Object>> changed = new HashMap<>();
        for (String key : keys) {
            Object oldField = oldMap.get(key);
            Object newField = newMap.get(key);
            if (!Objects.equals(oldField, newField)) {
                HashMap<String, Object> delta = new HashMap<>();
                delta.put("old", oldField);
                delta.put("new", newField);
                changed.put(key, delta);
            }
        }
        if (changed.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(changed);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Object sanitize(Object value, String key) {
        if (value == null) return null;
        if (key != null && isSensitiveKey(key)) return "***REDACTED***";
        if (value instanceof Map<?, ?> map) {
            HashMap<String, Object> clean = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String childKey = String.valueOf(entry.getKey());
                clean.put(childKey, sanitize(entry.getValue(), childKey));
            }
            return clean;
        }
        if (value instanceof List<?> list) {
            ArrayList<Object> clean = new ArrayList<>(list.size());
            for (Object item : list) clean.add(sanitize(item, key));
            return clean;
        }
        if (value.getClass().getName().startsWith("java.")) return value;
        return sanitize(objectMapper.convertValue(value, new TypeReference<Map<String, Object>>() {}), key);
    }

    private Map<String, Object> toMap(Object value) {
        if (value == null) return Map.of();
        try {
            Object clean = sanitize(value, null);
            if (clean instanceof Map<?, ?> map) {
                HashMap<String, Object> converted = new HashMap<>();
                for (Map.Entry<?, ?> entry : map.entrySet()) converted.put(String.valueOf(entry.getKey()), entry.getValue());
                return converted;
            }
            return objectMapper.convertValue(clean, new TypeReference<Map<String, Object>>() {});
        } catch (IllegalArgumentException ex) {
            return Map.of();
        }
    }

    private boolean isSensitiveKey(String key) {
        return SENSITIVE_FIELDS.contains(key.toLowerCase(Locale.ROOT).replace("_", ""));
    }

    private void saveSafely(AuditLog logEntry) {
        try {
            auditLogRepository.save(logEntry);
        } catch (Exception ex) {
            log.error("Failed to save audit log entityType={} entityId={} action={}",
                    logEntry.getEntityType(), logEntry.getEntityId(), logEntry.getAction(), ex);
            saveDeadLetter(logEntry, ex);
        }
    }

    private void saveDeadLetter(AuditLog logEntry, Exception ex) {
        try {
            deadLetterRepository.save(AuditLogDeadLetter.builder()
                    .auditLog(logEntry)
                    .errorMessage(ex.getMessage())
                    .retryCount(0)
                    .resolved(false)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .nextRetryAt(Instant.now().plusMillis(deadLetterRetryDelayMs))
                    .build());
        } catch (Exception deadLetterEx) {
            log.error("Failed to save audit dead-letter", deadLetterEx);
        }
    }

    private String resolveRequestId(String requestId) {
        if (requestId != null && !requestId.isBlank()) return requestId;
        String context = AuditRequestContext.getRequestId();
        return (context != null && !context.isBlank()) ? context : "REQ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String resolveSessionId(String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) return sessionId;
        return AuditRequestContext.getSessionId();
    }

    private String normalizeRole(String role) {
        return (role == null || role.isBlank()) ? AuditConstants.ROLE_SYSTEM : role.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeEntityType(String entityType) {
        if (entityType == null || entityType.isBlank()) return AuditConstants.ENTITY_DATABASE;
        String normalized = entityType.trim().replace("-", "_").replace(" ", "_").toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "CUSTOMER", "CUSTOMERS" -> AuditConstants.ENTITY_CUSTOMER;
            case "APPLICATION", "APPLICATIONS" -> AuditConstants.ENTITY_APPLICATION;
            case "LOAN", "LOANS" -> AuditConstants.ENTITY_LOAN;
            case "DISBURSEMENT", "DISBURSEMENTS" -> AuditConstants.ENTITY_DISBURSEMENT;
            case "TRANSACTION", "TRANSACTIONS" -> AuditConstants.ENTITY_TRANSACTION;
            case "REPAYMENTSCHEDULE", "REPAYMENT_SCHEDULE", "REPAYMENT_SCHEDULES" -> AuditConstants.ENTITY_REPAYMENT_SCHEDULE;
            case "DOCUMENT", "DOCUMENTS" -> AuditConstants.ENTITY_DOCUMENT;
            case "KYC" -> AuditConstants.ENTITY_KYC;
            case "TWOFACTORAUTH", "TWO_FACTOR_AUTH" -> AuditConstants.ENTITY_TWO_FACTOR_AUTH;
            case "REFRESHTOKEN", "REFRESH_TOKEN" -> AuditConstants.ENTITY_REFRESH_TOKEN;
            case "FILE", "FILES" -> AuditConstants.ENTITY_FILE;
            case "FORECLOSURE", "FORECLOSURES" -> AuditConstants.ENTITY_FORECLOSURE;
            default -> normalized;
        };
    }

    private String resolveCurrentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null) return auth.getName();
        return AuditConstants.SYSTEM_USER;
    }

    private String resolveCurrentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return AuditConstants.ROLE_SYSTEM;
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String role = authority.getAuthority();
            if (role != null && role.startsWith("ROLE_")) return role.substring(5).toUpperCase(Locale.ROOT);
        }
        return AuditConstants.ROLE_SYSTEM;
    }

    private String loadLatestArchiveChecksum() {
        AuditLogArchive last = mongoTemplate.findOne(new Query().with(Sort.by(Sort.Direction.DESC, "originalTimestamp")).limit(1), AuditLogArchive.class);
        return (last == null || last.getChecksum() == null) ? "GENESIS" : last.getChecksum();
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute checksum", ex);
        }
    }
}
