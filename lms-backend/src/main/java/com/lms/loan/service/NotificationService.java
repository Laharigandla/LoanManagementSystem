package com.lms.loan.service;

import com.lms.loan.dto.request.NotificationRequest;
import com.lms.loan.dto.response.NotificationResponse;
import com.lms.loan.enum_.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface NotificationService {

    /**
     * Create and send a notification to a customer
     */
    NotificationResponse createNotification(NotificationRequest request);

    /**
     * Create notification with predefined type (auto-fills title/message)
     */
    NotificationResponse createNotification(
            NotificationType type,
            String customerId,
            Map<String, String> placeholders
    );

    /**
     * Quick notification creation
     */
    void notifyCustomer(
            String customerId,
            NotificationType type,
            String loanId
    );

    /**
     * Get notification by ID
     */
    NotificationResponse getById(String notificationId, String actor, boolean adminUser);

    /**
     * Get all notifications for a customer (paginated)
     */
    Page<NotificationResponse> getCustomerNotifications(
            String customerId,
            Pageable pageable
    );

    /**
     * Get unread notifications for a customer
     */
    List<NotificationResponse> getUnreadNotifications(String customerId);

    /**
     * Get unread count
     */
    long getUnreadCount(String customerId);

    /**
     * Mark notification as read
     */
    void markAsRead(String notificationId, String actor, boolean adminUser);

    /**
     * Mark all notifications as read for a customer
     */
    void markAllAsRead(String customerId);

    /**
     * Delete notification
     */
    void deleteNotification(String notificationId, String actor, boolean adminUser);

    /**
     * Archive notification
     */
    void archiveNotification(String notificationId, String actor, boolean adminUser);
}
