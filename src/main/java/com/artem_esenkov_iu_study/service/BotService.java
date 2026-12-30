package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.model.Bot;
import org.springframework.stereotype.Service;
import java.util.List;
import com.artem_esenkov_iu_study.repository.BotRepository;
import com.artem_esenkov_iu_study.security.TokenEncryptionService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.artem_esenkov_iu_study.Telegram.TelegramService;
import java.util.Objects;


@Service
public class BotService {

    private final BotRepository botRepository;
    private final TokenEncryptionService tokenEncryptionService;
    private final TelegramService telegramService;

    public BotService(
            BotRepository botRepository,
            TokenEncryptionService tokenEncryptionService,
            TelegramService telegramService
    ) {
        this.botRepository = botRepository;
        this.tokenEncryptionService = tokenEncryptionService;
        this.telegramService = telegramService;
    }


    public List<Bot> getAllBots() {
        return botRepository.findAll();
    }
    

    public Bot getBotById(Long id) {
        return botRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bot not found"));
    }


    @Transactional
    public Bot createBot(Bot bot) {
        String token = bot.getBotToken();

        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bot token is required");
        }

        telegramService.verifyIdentity(
            token.trim(), bot.getTelegramUsername()
        );

        bot.setId(null);
        bot.setBotToken(null);
        bot.setEncryptedBotToken(null);

        Bot savedBot = botRepository.save(bot);

        String encryptedToken = tokenEncryptionService.encrypt(token.trim(), savedBot.getId());

        savedBot.setEncryptedBotToken(encryptedToken);

        return botRepository.save(savedBot);
    }


    @Transactional
    public void deleteBot(Long id) {

        Bot bot = botRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Bot not found"
        ));

        botRepository.delete(bot);
    
    }


    @Transactional
    public Bot updateBot(Long id, Bot updatedBot) {

        Bot existingBot = botRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bot not found"));

        String newToken = updatedBot.getBotToken();

        if (newToken != null && !newToken.isBlank()) {

            telegramService.verifyIdentity(newToken.trim(), updatedBot.getTelegramUsername());

            existingBot.setEncryptedBotToken(tokenEncryptionService.encrypt(newToken.trim(),existingBot.getId()));

        } else if (!Objects.equals(existingBot.getTelegramUsername(), updatedBot.getTelegramUsername())) {

            telegramService.verifyStoredIdentity(existingBot, updatedBot.getTelegramUsername());
        }

        existingBot.setName(updatedBot.getName());
        existingBot.setType(updatedBot.getType());
        existingBot.setTelegramUsername(updatedBot.getTelegramUsername());
        existingBot.setDescription(updatedBot.getDescription());

        if (updatedBot.getStatus() != null) {
            existingBot.setStatus(updatedBot.getStatus());
        }

        return botRepository.save(existingBot);

    }

}
