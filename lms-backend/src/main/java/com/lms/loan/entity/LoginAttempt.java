package com.lms.loan.entity;


import com.lms.loan.enum_.LoginStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
@Document(collection = "login_attempts")
public class LoginAttempt extends Auditable {

    @Id
    private String id;

    @Indexed
    private String email;

    @Indexed
    private String customerId;

    private String ipAddress;
    private String deviceInfo;
    private String location; // Country/City if available

    private LoginStatus status;
    private String failureReason;

    @Indexed
    private LocalDateTime attemptTime;

    @Builder.Default
    private boolean suspicious = false;
    private String suspiciousReason;
}
