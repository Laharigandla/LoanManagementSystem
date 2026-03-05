package com.lms.loan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EncryptionConfig {

    @Value("${encryption.secret}")
    private String encryptionSecret;

    @Value("${encryption.algorithm}")
    private String algorithm;

    public String getEncryptionSecret() {
        return encryptionSecret;
    }

    public String getAlgorithm() {
        return algorithm;
    }
}
