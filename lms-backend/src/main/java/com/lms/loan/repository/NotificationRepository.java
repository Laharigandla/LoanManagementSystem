package com.lms.loan.repository;

import com.lms.loan.entity.Notification;
import com.lms.loan.enum_.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, String> {

    // Get all notifications for a customer (paginated)
    Page<Notification> findByCustomerIdOrderByCreatedAtDesc(
            String customerId, Pageable pageable);

    // Get unread notifications for a customer
    List<Notification> findByCustomerIdAndStatusOrderByCreatedAtDesc(
            String customerId, NotificationStatus status);

    // Count unread notifications
    long countByCustomerIdAndStatus(String customerId, NotificationStatus status);

    // Get notifications by type
    List<Notification> findByCustomerIdAndTypeOrderByCreatedAtDesc(
            String customerId, com.lms.loan.enum_.NotificationType type);
}