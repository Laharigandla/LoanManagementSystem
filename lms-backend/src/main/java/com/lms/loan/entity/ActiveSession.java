package com.lms.loan.entity;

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
@Document(collection = "active_sessions")
public class ActiveSession extends Auditable {

    @Id
    private String sessionId;

    @Indexed
    private String customerId;

    private String refreshToken;

    private String ipAddress;
    private String deviceInfo;
    private String location;

    private LocalDateTime loginTime;
    private LocalDateTime lastActivity;
    private LocalDateTime expiresAt;

    @Builder.Default
    private boolean active = true;
}
