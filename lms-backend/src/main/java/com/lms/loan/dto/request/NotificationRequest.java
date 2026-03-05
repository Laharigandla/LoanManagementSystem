package com.lms.loan.dto.request;

import com.lms.loan.enum_.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    @NotBlank(message = "Customer ID is required")
    private String customerId;

    private String loanId;

    private String applicationId;

    private String disbursementId;

    private String transactionId;

    @NotNull(message = "Notification type is required")
    private NotificationType type;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Message is required")
    private String message;

    private Integer priority; // 1-5, default 3

    private String actionUrl; // Optional URL to navigate to

    private String createdBy;
}