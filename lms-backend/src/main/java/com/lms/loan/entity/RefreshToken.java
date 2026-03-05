package com.lms.loan.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "refresh_tokens")
public class RefreshToken {

    @Id
    private String id;

    @Indexed(unique = true)
    private String token;

    @Indexed
    private String customerId;

    private LocalDateTime expiryDate;
    private LocalDateTime createdAt;

    private String ipAddress;
    private String deviceInfo;

    @Builder.Default
    private boolean revoked = false;
    private LocalDateTime revokedAt;
}
