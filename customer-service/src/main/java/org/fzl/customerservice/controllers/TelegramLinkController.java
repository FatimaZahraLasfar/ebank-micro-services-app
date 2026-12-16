
package org.fzl.customerservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fzl.customerservice.dto.TelegramLinkRequest;
import org.fzl.customerservice.dto.TelegramLinkResponse;
import org.fzl.customerservice.service.TelegramLinkService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class TelegramLinkController {

    private final TelegramLinkService telegramLinkService;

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
            @Valid @RequestBody TelegramLinkRequest request) {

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
}
