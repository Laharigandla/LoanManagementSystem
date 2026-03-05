package com.lms.loan.entity;

import com.lms.loan.enum_.NotificationStatus;
import com.lms.loan.enum_.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "notifications")
@CompoundIndexes({
        @CompoundIndex(name = "customer_status_idx", def = "{'customerId': 1, 'status': 1, 'createdAt': -1}")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    private String notificationId;

    @Indexed
    private String customerId;

    private String loanId;

    private String applicationId;

    private String disbursementId;

    private String transactionId;

    @Indexed
    private NotificationType type;

    @Indexed
    private NotificationStatus status;

    private String title;

    private String message;

    @Indexed
    private Instant createdAt;

    private Instant readAt;

    private String createdBy;

    // Priority for sorting (1 = High, 5 = Low)
    @Builder.Default
    private Integer priority = 3;

    // Optional: Link to navigate to
    private String actionUrl;
}