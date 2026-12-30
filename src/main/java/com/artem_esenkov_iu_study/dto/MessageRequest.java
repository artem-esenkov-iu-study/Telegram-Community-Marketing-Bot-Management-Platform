package com.artem_esenkov_iu_study.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MessageRequest(

    @NotNull(message = "Bot ID is required")
        @Positive(message = "Bot ID must be positive")
        Long botId,

        @NotBlank(message = "Message is required")
        @Size(max = 4096, message = "Message is too long")
        String message

) {}
