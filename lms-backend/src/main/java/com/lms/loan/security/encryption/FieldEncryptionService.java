package com.lms.loan.security.encryption;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class FieldEncryptionService {

    @Value("${encryption.secret}")
    private String encryptionSecret;

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_SIZE = 12;
    private static final int GCM_TAG_LENGTH = 128;
    private static final String CIPHERTEXT_PREFIX = "enc:v1:";

    // Encrypt sensitive data
    public String encrypt(String data) {
        if (data == null || data.isEmpty()) {
            return data;
        }

        try {
            // Generate random IV
            byte[] iv = new byte[IV_SIZE];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);

            // Create cipher
            SecretKeySpec keySpec = buildKeySpec();
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);

            // Encrypt data
            byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));

            // Combine IV + encrypted data
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);

            return CIPHERTEXT_PREFIX + Base64.getEncoder().encodeToString(combined);

        } catch (Exception e) {
            throw new RuntimeException("Error encrypting data", e);
        }
    }

    // Decrypt sensitive data
    public String decrypt(String encryptedData) {
        if (encryptedData == null || encryptedData.isEmpty()) {
            return encryptedData;
        }

        try {
            if (encryptedData.startsWith(CIPHERTEXT_PREFIX)) {
                return decryptPayload(encryptedData.substring(CIPHERTEXT_PREFIX.length()));
            }
            if (isLikelyLegacyCiphertext(encryptedData)) {
                return decryptPayload(encryptedData);
            }
            return encryptedData;

        } catch (Exception e) {
            throw new RuntimeException("Error decrypting data", e);
        }
    }

    private String decryptPayload(String base64Payload) throws Exception {
        byte[] combined = Base64.getDecoder().decode(base64Payload);
        if (combined.length <= IV_SIZE) {
            throw new IllegalArgumentException("Encrypted payload is invalid");
        }

        byte[] iv = new byte[IV_SIZE];
        System.arraycopy(combined, 0, iv, 0, IV_SIZE);
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);

        byte[] encrypted = new byte[combined.length - IV_SIZE];
        System.arraycopy(combined, IV_SIZE, encrypted, 0, encrypted.length);

        SecretKeySpec keySpec = buildKeySpec();
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);
        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    private boolean isLikelyLegacyCiphertext(String value) {
        try {
            byte[] decoded = Base64.getDecoder().decode(value);
            return decoded.length > IV_SIZE;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private SecretKeySpec buildKeySpec() {
        try {
            byte[] key = MessageDigest.getInstance("SHA-256")
                    .digest(encryptionSecret.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(key, "AES");
        } catch (Exception e) {
            throw new RuntimeException("Error deriving encryption key", e);
        }
    }
}
