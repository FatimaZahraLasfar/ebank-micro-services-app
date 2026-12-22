
package org.fzl.customerservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fzl.customerservice.dto.TelegramLinkRequest;
import org.fzl.customerservice.dto.TelegramLinkResponse;
import org.fzl.customerservice.service.TelegramLinkService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class TelegramLinkController {

    private final TelegramLinkService telegramLinkService;

    @Value("${app.internal.token}")
    private String internalToken;

    @PostMapping("/telegram/link-code")
    public ResponseEntity<Map<String, String>> generateCode(
            @AuthenticationPrincipal Jwt jwt) {

        Object clientIdClaim = jwt.getClaim("clientId");

        if (clientIdClaim == null) {
            return ResponseEntity.status(403).build();
        }

        Long customerId;

        try {
            customerId = Long.valueOf(clientIdClaim.toString());
        } catch (NumberFormatException e) {
            return ResponseEntity.status(403).build();
        }

        String code = telegramLinkService.generateCode(customerId);

        return ResponseEntity.ok(Map.of(
                "code", code,
                "expiresIn", "300 seconds"
        ));
    }

    @PostMapping("/internal/telegram/link")
    public ResponseEntity<TelegramLinkResponse> linkAccount(
            @RequestHeader(
                    value = "X-Internal-Token",
                    required = false
            ) String suppliedToken,
            @Valid @RequestBody TelegramLinkRequest request) {

        if (!isValidInternalToken(suppliedToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Long customerId = telegramLinkService.linkTelegramAccount(
                request.code(),
                request.chatId()
        );

        return ResponseEntity.ok(
                new TelegramLinkResponse(
                        "Telegram account linked successfully",
                        customerId
                )
        );
    }
    @GetMapping("/internal/telegram/customer")
    public ResponseEntity<Map<String, Long>> getLinkedCustomer(
            @RequestHeader(value = "X-Internal-Token", required = false)
            String suppliedToken,
            @RequestParam Long chatId) {

        if (!isValidInternalToken(suppliedToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            Long customerId =
                    telegramLinkService.findCustomerIdByTelegramChatId(chatId);

            return ResponseEntity.ok(Map.of("customerId", customerId));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private boolean isValidInternalToken(String suppliedToken) {
        if (suppliedToken == null || internalToken == null
                || internalToken.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                internalToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8)
        );
    }
}
