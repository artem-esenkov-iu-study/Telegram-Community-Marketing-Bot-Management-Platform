package com.artem_esenkov_iu_study.Telegram;

import com.artem_esenkov_iu_study.model.Bot;
import com.artem_esenkov_iu_study.security.TokenEncryptionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import org.springframework.web.client.HttpClientErrorException;

@Service
public class TelegramService {

    private final RestTemplate restTemplate;
    private final TokenEncryptionService tokenEncryptionService;

    public TelegramService(
            RestTemplate restTemplate,
            TokenEncryptionService tokenEncryptionService
    ) {
        this.restTemplate = restTemplate;
        this.tokenEncryptionService = tokenEncryptionService;
    }

    private String resolveToken(Bot bot) {

        if (!bot.isTokenConfigured()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bot token is not configured");
        }

        return tokenEncryptionService.decrypt(bot.getEncryptedBotToken(), bot.getId());
    }

    public void sendMessage(Bot bot, String chatId, String text) {

        if (!"active".equalsIgnoreCase(bot.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Inactive bots cannot send messages");
        }

        sendMessage(resolveToken(bot), chatId, text);
    }

    public void sendMessage(String botToken, String chatId, String text) {
        String url = "https://api.telegram.org/bot{token}/sendMessage";

        Map<String, Object> request = Map.of("chat_id", chatId, "text", text);

        try {TelegramResponse response = restTemplate.postForObject(url, request, TelegramResponse.class, botToken);

            if (response == null || !response.ok()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Telegram rejected the message");
            }

        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Telegram request failed");
        }
    }

    public Integer getChatMemberCount(Bot bot, String chatId) {

        String token = resolveToken(bot);

        String url = "https://api.telegram.org/bot{token}/getChatMemberCount";

        try {MemberCountResponse response = restTemplate.postForObject(url, Map.of("chat_id", chatId), MemberCountResponse.class, token);

            if (response == null || !response.ok() || response.result() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not retrieve member count");
            }

            return response.result();

        } catch (RestClientException exception) {

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Telegram request failed");
        }
    }

    private record TelegramResponse(boolean ok) {}
    private record MemberCountResponse(boolean ok, Integer result) {}

    public void verifyStoredIdentity(Bot bot, String username) {
    verifyIdentity(resolveToken(bot), username);
}

    public void verifyIdentity(String token, String username) {

        if (!token.matches("[0-9]{1,20}:[A-Za-z0-9_-]{20,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Telegram bot token");
        }

        IdentityResponse response;

        try {
            response = restTemplate.postForObject("https://api.telegram.org/bot{token}/getMe", Map.of(), IdentityResponse.class, token);

        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Telegram bot token");
        } catch (RestClientException e) {
            throw verificationUnavailable();
        }

        if (response == null || !response.ok() || response.result() == null || response.result().username() == null || response.result().username().isBlank()) {
            throw verificationUnavailable();
        }

        if (!response.result().username().equalsIgnoreCase(username.replaceFirst("^@", ""))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telegram username does not match the token");
        }
    }

    private ResponseStatusException verificationUnavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cannot verify bot with Telegram. Try again later");
    }

    private record IdentityResponse(boolean ok, Identity result) {}
    private record Identity(String username) {}
}
