
package org.fzl.customerservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;

public record TelegramLinkRequest(
        @NotBlank
        @Pattern(regexp = "\\d{8}")
        String code,

        @NotNull
        Long chatId
) {}
