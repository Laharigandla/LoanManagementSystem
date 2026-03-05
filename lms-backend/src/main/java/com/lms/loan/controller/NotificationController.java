package com.lms.loan.controller;

import com.lms.loan.dto.request.NotificationRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.NotificationResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private String actor(Authentication authentication) {
        return authentication != null ? authentication.getName() : "system";
    }

    /**
     * Create a new notification
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NotificationResponse> createNotification(
            @Valid @RequestBody NotificationRequest request) {

        log.info("Creating notification for customer: {}", request.getCustomerId());

        NotificationResponse response = notificationService.createNotification(request);
        return ApiResponse.success(response, "Notification created successfully");
    }

    /**
     * Get notification by ID
     */
    @GetMapping("/{notificationId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<NotificationResponse> getNotification(
            @PathVariable String notificationId) {
        Authentication authentication = authentication();

        log.debug("Fetching notification: {}", notificationId);

        NotificationResponse response = notificationService.getById(
                notificationId,
                actor(authentication),
                isAdmin(authentication));
        return ApiResponse.success(response);
    }

    /**
     * Get all notifications for a customer (paginated)
     */
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<PageResponse<NotificationResponse>> getCustomerNotifications(
            @PathVariable String customerId,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {

        log.debug("Fetching notifications for customer: {}", customerId);

        Page<NotificationResponse> page = notificationService
                .getCustomerNotifications(customerId, pageable);

        return ApiResponse.success(PageResponse.of(page));
    }

    /**
     * Get unread notifications for a customer
     */
    @GetMapping("/customer/{customerId}/unread")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<List<NotificationResponse>> getUnreadNotifications(
            @PathVariable String customerId) {

        log.debug("Fetching unread notifications for customer: {}", customerId);

        List<NotificationResponse> unread = notificationService
                .getUnreadNotifications(customerId);

        return ApiResponse.success(unread);
    }

    /**
     * Get unread count
     */
    @GetMapping("/customer/{customerId}/unread-count")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<Long> getUnreadCount(@PathVariable String customerId) {

        long count = notificationService.getUnreadCount(customerId);
        return ApiResponse.success(count);
    }

    /**
     * Mark notification as read
     */
    @PutMapping("/{notificationId}/read")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<Void> markAsRead(@PathVariable String notificationId) {
        Authentication authentication = authentication();

        log.info("Marking notification as read: {}", notificationId);

        notificationService.markAsRead(notificationId, actor(authentication), isAdmin(authentication));
        return ApiResponse.success(null, "Notification marked as read");
    }

    /**
     * Mark all notifications as read
     */
    @PutMapping("/customer/{customerId}/read-all")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<Void> markAllAsRead(@PathVariable String customerId) {

        log.info("Marking all notifications as read for customer: {}", customerId);

        notificationService.markAllAsRead(customerId);
        return ApiResponse.success(null, "All notifications marked as read");
    }

    /**
     * Delete notification
     */
    @DeleteMapping("/{notificationId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ApiResponse<Void> deleteNotification(@PathVariable String notificationId) {
        Authentication authentication = authentication();

        log.info("Deleting notification: {}", notificationId);

        notificationService.deleteNotification(notificationId, actor(authentication), isAdmin(authentication));
        return ApiResponse.success(null, "Notification deleted successfully");
    }

    /**
     * Archive notification
     */
    @PutMapping("/{notificationId}/archive")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<Void> archiveNotification(@PathVariable String notificationId) {
        Authentication authentication = authentication();

        log.info("Archiving notification: {}", notificationId);

        notificationService.archiveNotification(notificationId, actor(authentication), isAdmin(authentication));
        return ApiResponse.success(null, "Notification archived successfully");
    }
}
