package com.artem_esenkov_iu_study.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.artem_esenkov_iu_study.security.TokenEncryptionService;
import java.security.SecureRandom;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;


class TokenEncryptionServiceTest {

    private TokenEncryptionService encryptionService;

    @BeforeEach
    void setUp() {

        byte[] key = new byte[32];

        new SecureRandom().nextBytes(key);

        String encodedKey = Base64.getEncoder().encodeToString(key);

        encryptionService = new TokenEncryptionService(encodedKey);
    }

    @Test
    void shouldEncryptAndDecryptToken() {

        String token = "example-test-token";
        String encrypted = encryptionService.encrypt(token, 1L);
        String decrypted = encryptionService.decrypt(encrypted, 1L);

        assertNotEquals(token, encrypted);
        assertEquals(token, decrypted);
    }

    @Test
    void shouldProduceDifferentEncryptedValues() {

        String token = "example-test-token";
        String first = encryptionService.encrypt(token, 1L);
        String second = encryptionService.encrypt(token, 1L);

        assertNotEquals(first, second);
    }

    @Test
    void shouldRejectIncorrectBotId() {

        String encrypted = encryptionService.encrypt("example-test-token", 1L);

        assertThrows(IllegalStateException.class,
                () -> encryptionService.decrypt(
                        encrypted, 2L
                )
        );
    }

    @Test
    void shouldRejectInvalidKeyLength() {

        String invalidKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(IllegalStateException.class,
                () -> new TokenEncryptionService(invalidKey)
        );
    }

    @Test
    void shouldRejectEmptyToken() {

        assertThrows(IllegalArgumentException.class,
                () -> encryptionService.encrypt("", 1L)
        );
    }
}
