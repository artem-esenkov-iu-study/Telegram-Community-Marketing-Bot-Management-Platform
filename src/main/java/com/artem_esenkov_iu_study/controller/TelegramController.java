package com.artem_esenkov_iu_study.controller;

import com.artem_esenkov_iu_study.Telegram.TelegramService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/telegram")
@Profile("dev")
public class TelegramController {

    private final TelegramService telegramService;
    private final String testBotToken;
    private final String testChatId;

    public TelegramController(
            TelegramService telegramService,
            @Value("${telegram.test.bot-token}") String testBotToken,
            @Value("${telegram.test.chat-id}") String testChatId
    ) {
        this.telegramService = telegramService;
        this.testBotToken = testBotToken;
        this.testChatId = testChatId;
    }

    @PostMapping("/test")
    public ResponseEntity<String> sendTestMessage() {

        telegramService.sendMessage(testBotToken, testChatId, "Hello from Spring!");
        return ResponseEntity.ok("Test message sent");
    }
}
