package com.lms.loan.audit;

import com.lms.loan.constant.AuditConstants;
import com.lms.loan.entity.AuditLog;
import com.lms.loan.entity.AuditLogArchive;
import com.lms.loan.entity.AuditLogDeadLetter;
import com.lms.loan.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class RepositoryAuditAspect {

    private final AuditService auditService;
    private final MongoTemplate mongoTemplate;

    @Around("execution(* com.lms.loan.repository..*.save(..)) || " +
            "execution(* com.lms.loan.repository..*.saveAll(..)) || " +
            "execution(* com.lms.loan.repository..*.delete(..)) || " +
            "execution(* com.lms.loan.repository..*.deleteById(..))")
    public Object auditRepositoryChanges(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        List<EntityChange> beforeChanges = captureBeforeChanges(joinPoint, methodName, args);
        Object result = joinPoint.proceed();
        emitChangeLogs(joinPoint, methodName, args, result, beforeChanges);
        return result;
    }

    private List<EntityChange> captureBeforeChanges(ProceedingJoinPoint joinPoint, String methodName, Object[] args) {
        List<EntityChange> changes = new ArrayList<>();
        if (args == null || args.length == 0) {
            return changes;
        }

        try {
            if ("save".equals(methodName) && args[0] != null) {
                addBeforeSave(changes, args[0]);
            } else if ("saveAll".equals(methodName) && args[0] instanceof Iterable<?> iterable) {
                for (Object entity : iterable) {
                    if (entity != null) {
                        addBeforeSave(changes, entity);
                    }
                }
            } else if ("delete".equals(methodName) && args[0] != null) {
                Object entity = args[0];
                if (!isExcludedEntity(entity.getClass())) {
                    changes.add(new EntityChange(entity.getClass(), extractId(entity), entity, null));
                }
            } else if ("deleteById".equals(methodName) && args[0] != null) {
                Class<?> entityClass = resolveEntityClass(joinPoint.getSignature().getDeclaringTypeName());
                if (entityClass != null && !isExcludedEntity(entityClass)) {
                    Object existing = mongoTemplate.findById(String.valueOf(args[0]), entityClass);
                    changes.add(new EntityChange(entityClass, args[0], existing, null));
                }
            }
        } catch (Exception ex) {
            log.debug("Skipping repository pre-capture for method={}", methodName, ex);
        }
        return changes;
    }

    private void emitChangeLogs(ProceedingJoinPoint joinPoint, String methodName, Object[] args, Object result, List<EntityChange> beforeChanges) {
        try {
            if ("save".equals(methodName) && result != null) {
                emitSave(result, beforeChanges.isEmpty() ? null : beforeChanges.get(0).beforeState());
            } else if ("saveAll".equals(methodName) && result instanceof Iterable<?> iterable) {
                int index = 0;
                for (Object saved : iterable) {
                    Object before = index < beforeChanges.size() ? beforeChanges.get(index).beforeState() : null;
                    if (saved != null) {
                        emitSave(saved, before);
                    }
                    index++;
                }
            } else if ("delete".equals(methodName) && args != null && args.length > 0 && args[0] != null) {
                Object entity = args[0];
                if (!isExcludedEntity(entity.getClass())) {
                    String entityType = entityTypeFromClass(entity.getClass());
                    String entityId = stringId(extractId(entity));
                    auditService.logDatabaseChange(entityType, entityId, entity, null, AuditConstants.ACTION_DB_DELETED);
                }
            } else if ("deleteById".equals(methodName) && args != null && args.length > 0) {
                Class<?> entityClass = resolveEntityClass(joinPoint.getSignature().getDeclaringTypeName());
                if (entityClass != null && !isExcludedEntity(entityClass)) {
                    Object before = beforeChanges.isEmpty() ? null : beforeChanges.get(0).beforeState();
                    String entityType = entityTypeFromClass(entityClass);
                    String entityId = stringId(args[0]);
                    auditService.logDatabaseChange(entityType, entityId, before, null, AuditConstants.ACTION_DB_DELETED);
                }
            }
        } catch (Exception ex) {
            log.debug("Skipping repository post-audit for method={}", methodName, ex);
        }
    }

    private void addBeforeSave(List<EntityChange> changes, Object entity) {
        if (isExcludedEntity(entity.getClass())) {
            return;
        }
        Object id = extractId(entity);
        Object before = (id == null) ? null : mongoTemplate.findById(String.valueOf(id), entity.getClass());
        changes.add(new EntityChange(entity.getClass(), id, before, entity));
    }

    private void emitSave(Object savedEntity, Object beforeState) {
        Class<?> entityClass = savedEntity.getClass();
        if (isExcludedEntity(entityClass)) {
            return;
        }
        String entityType = entityTypeFromClass(entityClass);
        String entityId = stringId(extractId(savedEntity));
        String action = beforeState == null ? AuditConstants.ACTION_DB_CREATED : AuditConstants.ACTION_DB_UPDATED;
        auditService.logDatabaseChange(entityType, entityId, beforeState, savedEntity, action);
    }

    private String entityTypeFromClass(Class<?> entityClass) {
        String simple = entityClass.getSimpleName();
        if ("Documents".equals(simple)) {
            return AuditConstants.ENTITY_DOCUMENT;
        }
        return simple.toUpperCase();
    }

    private boolean isExcludedEntity(Class<?> entityClass) {
        return AuditLog.class.isAssignableFrom(entityClass)
                || AuditLogDeadLetter.class.isAssignableFrom(entityClass)
                || AuditLogArchive.class.isAssignableFrom(entityClass);
    }

    private Object extractId(Object entity) {
        Field[] fields = entity.getClass().getDeclaredFields();
        for (Field field : fields) {
            if (field.isAnnotationPresent(Id.class) || "id".equalsIgnoreCase(field.getName()) || field.getName().endsWith("Id")) {
                try {
                    field.setAccessible(true);
                    return field.get(entity);
                } catch (IllegalAccessException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private String stringId(Object id) {
        return id == null ? "UNKNOWN" : String.valueOf(id);
    }

    private Class<?> resolveEntityClass(String declaringTypeName) {
        try {
            String repo = declaringTypeName.substring(declaringTypeName.lastIndexOf('.') + 1);
            String candidate = repo.replace("Repository", "");
            try {
                return Class.forName("com.lms.loan.entity." + candidate);
            } catch (ClassNotFoundException ignored) {
                if ("Document".equals(candidate)) {
                    return Class.forName("com.lms.loan.entity.Documents");
                }
                return null;
            }
        } catch (Exception ex) {
            return null;
        }
    }

    private record EntityChange(Class<?> entityClass, Object entityId, Object beforeState, Object afterState) {
    }
}
