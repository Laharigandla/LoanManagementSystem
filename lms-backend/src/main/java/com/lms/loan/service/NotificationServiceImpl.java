package com.lms.loan.service;

import com.lms.loan.dto.request.NotificationRequest;
import com.lms.loan.dto.response.NotificationResponse;
import com.lms.loan.entity.Notification;
import com.lms.loan.enum_.NotificationStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.exception.NotificationNotFoundException;
import com.lms.loan.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public NotificationResponse createNotification(NotificationRequest request) {
        log.info("Creating notification for customer: {}, type: {}",
                request.getCustomerId(), request.getType());

        Notification notification = Notification.builder()
                .customerId(request.getCustomerId())
                .loanId(request.getLoanId())
                .applicationId(request.getApplicationId())
                .disbursementId(request.getDisbursementId())
                .transactionId(request.getTransactionId())
                .type(request.getType())
                .status(NotificationStatus.UNREAD)
                .title(request.getTitle())
                .message(request.getMessage())
                .priority(request.getPriority() != null ? request.getPriority() : 3)
                .actionUrl(request.getActionUrl())
                .createdAt(Instant.now())
                .createdBy(request.getCreatedBy() != null ? request.getCreatedBy() : "SYSTEM")
                .build();

        Notification saved = notificationRepository.save(notification);
        log.info("✅ Notification created with ID: {}", saved.getNotificationId());

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public NotificationResponse createNotification(
            NotificationType type,
            String customerId,
            Map<String, String> placeholders) {

        String title = type.getDefaultTitle();
        String message = buildMessage(type, placeholders);

        NotificationRequest request = NotificationRequest.builder()
                .customerId(customerId)
                .type(type)
                .title(title)
                .message(message)
                .loanId(placeholders.get("loanId"))
                .applicationId(placeholders.get("applicationId"))
                .disbursementId(placeholders.get("disbursementId"))
                .transactionId(placeholders.get("transactionId"))
                .build();

        return createNotification(request);
    }

    @Override
    @Transactional
    public void notifyCustomer(String customerId, NotificationType type, String loanId) {
        Map<String, String> data = Map.of("loanId", loanId != null ? loanId : "");
        createNotification(type, customerId, data);
    }

    @Override
    public NotificationResponse getById(String notificationId, String actor, boolean adminUser) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        "Notification not found with ID: " + notificationId));
        assertOwnership(notification, actor, adminUser);

        return mapToResponse(notification);
    }

    @Override
    public Page<NotificationResponse> getCustomerNotifications(
            String customerId, Pageable pageable) {

        log.debug("Fetching notifications for customer: {}", customerId);

        return notificationRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public List<NotificationResponse> getUnreadNotifications(String customerId) {
        log.debug("Fetching unread notifications for customer: {}", customerId);

        return notificationRepository
                .findByCustomerIdAndStatusOrderByCreatedAtDesc(
                        customerId, NotificationStatus.UNREAD)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public long getUnreadCount(String customerId) {
        return notificationRepository.countByCustomerIdAndStatus(
                customerId, NotificationStatus.UNREAD);
    }

    @Override
    @Transactional
    public void markAsRead(String notificationId, String actor, boolean adminUser) {
        log.debug("Marking notification as read: {}", notificationId);

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        "Notification not found with ID: " + notificationId));
        assertOwnership(notification, actor, adminUser);

        if (notification.getStatus() == NotificationStatus.UNREAD) {
            notification.setStatus(NotificationStatus.READ);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
            log.info("✅ Notification marked as read: {}", notificationId);
        }
    }

    @Override
    @Transactional
    public void markAllAsRead(String customerId) {
        log.info("Marking all notifications as read for customer: {}", customerId);

        List<Notification> unreadNotifications = notificationRepository
                .findByCustomerIdAndStatusOrderByCreatedAtDesc(
                        customerId, NotificationStatus.UNREAD);

        unreadNotifications.forEach(notification -> {
            notification.setStatus(NotificationStatus.READ);
            notification.setReadAt(Instant.now());
        });

        notificationRepository.saveAll(unreadNotifications);
        log.info("✅ Marked {} notifications as read", unreadNotifications.size());
    }

    @Override
    @Transactional
    public void deleteNotification(String notificationId, String actor, boolean adminUser) {
        log.info("Deleting notification: {}", notificationId);

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        "Notification not found with ID: " + notificationId));
        assertOwnership(notification, actor, adminUser);

        notificationRepository.deleteById(notificationId);
        log.info("✅ Notification deleted: {}", notificationId);
    }

    @Override
    @Transactional
    public void archiveNotification(String notificationId, String actor, boolean adminUser) {
        log.info("Archiving notification: {}", notificationId);

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        "Notification not found with ID: " + notificationId));
        assertOwnership(notification, actor, adminUser);

        notification.setStatus(NotificationStatus.ARCHIVED);
        notificationRepository.save(notification);
        log.info("✅ Notification archived: {}", notificationId);
    }

    // ========================================
    // HELPER METHODS
    // ========================================

    private String buildMessage(NotificationType type, Map<String, String> placeholders) {
        String baseMessage = type.getDefaultMessage();

        // Replace placeholders in message
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            baseMessage = baseMessage.replace(placeholder, entry.getValue());
        }

        // Add specific messages based on type
        switch (type) {
            case APPLICATION_APPROVED:
                return String.format("Congratulations! Your loan application (ID: %s) has been approved for ₹%s",
                        placeholders.getOrDefault("applicationId", "N/A"),
                        placeholders.getOrDefault("amount", "N/A"));

            case LOAN_DISBURSED:
                return String.format("Loan amount of ₹%s has been disbursed to your account. Loan ID: %s",
                        placeholders.getOrDefault("amount", "N/A"),
                        placeholders.getOrDefault("loanId", "N/A"));

            case DISBURSEMENT_PENDING:
                return "Your disbursement request has been created and is awaiting admin approval.";

            case DISBURSEMENT_APPROVED:
                return "Your disbursement request is approved and will be processed shortly.";

            case DISBURSEMENT_REJECTED:
                return String.format("Your disbursement request was rejected. Reason: %s",
                        placeholders.getOrDefault("reason", "Please contact support"));

            case EMI_DUE_REMINDER:
                return String.format("Your EMI of ₹%s is due on %s. Loan ID: %s",
                        placeholders.getOrDefault("emiAmount", "N/A"),
                        placeholders.getOrDefault("dueDate", "N/A"),
                        placeholders.getOrDefault("loanId", "N/A"));

            case PAYMENT_SUCCESS:
                return String.format("Payment of ₹%s received successfully. Transaction ID: %s",
                        placeholders.getOrDefault("amount", "N/A"),
                        placeholders.getOrDefault("transactionId", "N/A"));

            case PAYMENT_FAILED:
                return String.format("Payment of ₹%s failed. Please try again. Transaction ID: %s",
                        placeholders.getOrDefault("amount", "N/A"),
                        placeholders.getOrDefault("transactionId", "N/A"));

            case KYC_VERIFIED:
                return "Your KYC documents have been verified successfully.";

            case KYC_REJECTED:
                return String.format("Your KYC has been rejected. Reason: %s",
                        placeholders.getOrDefault("reason", "Please contact support"));

            case DOCUMENT_UPLOADED:
                return String.format("Your %s document (%s) has been uploaded successfully and is under review.",
                        placeholders.getOrDefault("documentType", "document"),
                        placeholders.getOrDefault("fileName", "file"));

            case DOCUMENT_VERIFIED:
                return String.format("Your %s document has been verified successfully.",
                        placeholders.getOrDefault("documentType", "document"));

            case DOCUMENT_REJECTED:
                return String.format("Your %s document has been rejected. Reason: %s",
                        placeholders.getOrDefault("documentType", "document"),
                        placeholders.getOrDefault("reason", "Please re-upload valid documents"));

            case DOCUMENT_REQUIRED:
                return String.format("Please upload the required %s documents to proceed with your application.",
                        placeholders.getOrDefault("documentType", ""));

            case PASSWORD_CHANGED:
                return "Your password has been changed successfully. If you did not make this change, please contact support immediately.";

            default:
                return baseMessage;
        }
    }

    private NotificationResponse mapToResponse(Notification notification) {
        return NotificationResponse.builder()
                .notificationId(notification.getNotificationId())
                .customerId(notification.getCustomerId())
                .loanId(notification.getLoanId())
                .applicationId(notification.getApplicationId())
                .disbursementId(notification.getDisbursementId())
                .transactionId(notification.getTransactionId())
                .type(notification.getType())
                .status(notification.getStatus())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .priority(notification.getPriority())
                .actionUrl(notification.getActionUrl())
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .build();
    }

    private void assertOwnership(Notification notification, String actor, boolean adminUser) {
        if (adminUser) {
            return;
        }
        if (actor == null || actor.isBlank() || !notification.getCustomerId().equals(actor)) {
            throw new AccessDeniedException("You are not authorized to access this notification.");
        }
    }
}
