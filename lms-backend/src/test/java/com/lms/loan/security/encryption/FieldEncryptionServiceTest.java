package com.lms.loan.security.encryption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FieldEncryptionServiceTest {

    private FieldEncryptionService service;

    @BeforeEach
    void setUp() {
        service = new FieldEncryptionService();
        ReflectionTestUtils.setField(service, "encryptionSecret", "test-secret-123456789012345678901234");
    }

    @Test
    void encryptAndDecrypt_roundTrip() {
        String plain = "ABCDE1234F";
        String encrypted = service.encrypt(plain);

        assertNotEquals(plain, encrypted);
        assertTrue(encrypted.startsWith("enc:v1:"));
        assertEquals(plain, service.decrypt(encrypted));
    }

    @Test
    void decrypt_plainText_returnsSameValue() {
        assertEquals("plain-text", service.decrypt("plain-text"));
    }
}
