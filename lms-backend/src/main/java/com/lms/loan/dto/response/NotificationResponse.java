package com.lms.loan.dto.response;

import com.lms.loan.enum_.NotificationStatus;
import com.lms.loan.enum_.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {

    private String notificationId;
    private String customerId;
    private String loanId;
    private String applicationId;
    private String disbursementId;
    private String transactionId;
    private NotificationType type;
    private NotificationStatus status;
    private String title;
    private String message;
    private Integer priority;
    private String actionUrl;
    private Instant createdAt;
    private Instant readAt;
}