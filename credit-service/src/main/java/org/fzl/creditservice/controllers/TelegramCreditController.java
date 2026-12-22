package org.fzl.creditservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.dto.TelegramCreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.services.TelegramCreditSubmissionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/telegram/credits")
@RequiredArgsConstructor
public class TelegramCreditController {

    private final TelegramCreditSubmissionService submissionService;

    @Value("${app.internal.token}")
    private String internalToken;

    @PostMapping
    public ResponseEntity<?> submit(
            @RequestHeader(
                    value = "X-Internal-Token",
                    required = false
            ) String suppliedToken,
            @Valid @RequestBody TelegramCreditRequestDTO dto) {

        if (!isValidToken(suppliedToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        CreditRequest request = submissionService.submit(dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(request);
    }

    private boolean isValidToken(String suppliedToken) {

        if (suppliedToken == null
                || suppliedToken.isBlank()
                || internalToken == null
                || internalToken.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                internalToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8)
        );
    }
}