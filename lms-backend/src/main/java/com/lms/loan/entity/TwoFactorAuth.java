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
@Document(collection = "two_factor_auth")
public class TwoFactorAuth {

    @Id
    private String id;

    @Indexed(unique = true)
    private String customerId;

    private String secret; // TOTP secret (encrypted)

    @Builder.Default
    private boolean enabled = false;
    @Builder.Default
    private boolean verified = false;

    private LocalDateTime enabledAt;
    private LocalDateTime createdAt;

    @Builder.Default
    private int backupCodesUsed = 0;
    private String[] backupCodes; // Store encrypted backup codes
}
