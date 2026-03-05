package com.lms.loan.dto.response;


import com.lms.loan.enum_.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {

    private String accessToken;
    private String refreshToken;
    @Builder.Default
    private String tokenType = "Bearer";
    private Long expiresIn; // in seconds

    private String customerId;
    private String email;
    private String name;
    private Role role;

    private boolean requires2FA;
    private boolean is2FAEnabled;

    private String message;
}
