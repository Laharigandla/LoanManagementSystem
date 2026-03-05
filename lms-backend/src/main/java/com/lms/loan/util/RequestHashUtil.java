package com.lms.loan.util;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class RequestHashUtil {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static String generateHash(Object body, String path, String method) {
        try {
            String payload =
                    method + "|" + path + "|" +
                            objectMapper.writeValueAsString(body);

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate request hash", e);
        }
    }
}
