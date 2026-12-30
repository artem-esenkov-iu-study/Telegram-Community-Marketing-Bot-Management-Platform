package com.artem_esenkov_iu_study.dto;

import com.artem_esenkov_iu_study.model.Bot;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


public record BotRequest(

        @NotBlank(message = "Bot name is required")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Bot type is required")
        @Size(max = 100)
        String type,

        @NotBlank(message = "Telegram username is required")
        @Size(max = 100)
        String telegramUsername,

        @Size(max = 255)
        String description,

        @NotBlank(message = "Bot status is required")
        @Pattern(regexp = "active|inactive", message = "Invalid bot status")
        String status,

        String botToken

) {

    public Bot toBot() {

        Bot bot = new Bot();

        bot.setName(name.trim());
        bot.setType(type.trim());
        bot.setTelegramUsername(telegramUsername.trim());
        bot.setDescription(description);
        bot.setStatus(status);
        bot.setBotToken(botToken);

        return bot;

    }


    @Override
    public String toString() {
        return "BotRequest[redacted]";
    }

}
