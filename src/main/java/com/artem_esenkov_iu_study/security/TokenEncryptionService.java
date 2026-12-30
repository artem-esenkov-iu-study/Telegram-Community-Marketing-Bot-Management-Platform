package com.artem_esenkov_iu_study.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class TokenEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION = "v1:";

    private static final int KEY_LENGTH = 32;
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public TokenEncryptionService(
            @Value("${app.security.encryption-key}")
            String encodedKey
    ) {

        byte[] keyBytes;

        try {
            keyBytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Invalid encryption key format"
            );
        }

        if (keyBytes.length != KEY_LENGTH) {
            throw new IllegalStateException(
                    "Encryption key must contain exactly 32 bytes"
            );
        }

        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    public String encrypt(String token, Long botId) {

        if (token == null || token.isBlank() || botId == null) {
            throw new IllegalArgumentException(
                    "Token and bot ID are required"
            );
        }

        try {

            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            GCMParameterSpec parameterSpec = new GCMParameterSpec(TAG_LENGTH, iv);

            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

            cipher.updateAAD(createAdditionalData(botId));

            byte[] encryptedToken = cipher.doFinal(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            ByteBuffer buffer = ByteBuffer.allocate(
                    iv.length + encryptedToken.length
            );

            buffer.put(iv);
            buffer.put(encryptedToken);

            return VERSION + Base64.getEncoder().encodeToString(buffer.array());

        } catch (GeneralSecurityException exception) {

            throw new IllegalStateException("Failed to encrypt bot token");
        }
    }

    public String decrypt(String encryptedToken, Long botId) {

        if (encryptedToken == null || !encryptedToken.startsWith(VERSION) || botId == null) {

            throw new IllegalArgumentException(
                    "Invalid encrypted token"
            );
        }

        try {

            byte[] decoded = Base64.getDecoder().decode(
                    encryptedToken.substring(VERSION.length())
            );

            if (decoded.length <= IV_LENGTH + TAG_LENGTH / 8) {
                throw new IllegalArgumentException();
            }

            ByteBuffer buffer = ByteBuffer.wrap(decoded);

            byte[] iv = new byte[IV_LENGTH];
            buffer.get(iv);

            byte[] encryptedBytes = new byte[buffer.remaining()];
            buffer.get(encryptedBytes);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            GCMParameterSpec parameterSpec = new GCMParameterSpec(TAG_LENGTH, iv);

            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

            cipher.updateAAD(createAdditionalData(botId));

            byte[] decryptedToken = cipher.doFinal(encryptedBytes);

            return new String(decryptedToken,StandardCharsets.UTF_8);

        } catch (GeneralSecurityException | IllegalArgumentException exception) {

            throw new IllegalStateException("Failed to decrypt bot token");
        }
    }

    private byte[] createAdditionalData(Long botId) {

        return ("telegram-bot:" + botId).getBytes(StandardCharsets.UTF_8);
    }
}
