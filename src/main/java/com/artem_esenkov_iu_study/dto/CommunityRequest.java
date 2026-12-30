package com.artem_esenkov_iu_study.dto;

import com.artem_esenkov_iu_study.model.Community;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


public record CommunityRequest(

        @NotBlank(message = "Community name is required")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Telegram link is required")
        @Size(max = 255)
        String telegramLink,

        @NotBlank(message = "Category is required")
        @Size(max = 100)
        String category,

        @Size(max = 255)
        String description,

        @NotBlank(message = "Community status is required")
        @Pattern(regexp = "active|inactive", message = "Invalid community status")
        String status,

        @NotBlank(message = "Chat ID is required")
        @Size(max = 100)
        String chatId

) {

    public Community toCommunity() {

        Community community = new Community();

        community.setName(name.trim());
        community.setTelegramLink(telegramLink.trim());
        community.setCategory(category.trim());
        community.setDescription(description);
        community.setStatus(status);
        community.setChatId(chatId.trim());

        return community;

    }

}
