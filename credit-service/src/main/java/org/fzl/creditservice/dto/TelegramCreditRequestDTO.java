package org.fzl.creditservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TelegramCreditRequestDTO(

        @NotNull
        Long chatId,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal amount,

        @NotNull
        @Min(1)
        Integer durationMonths,

        @NotBlank
        String submissionId

) {
}