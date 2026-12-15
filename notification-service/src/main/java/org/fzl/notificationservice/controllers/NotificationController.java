
package org.fzl.notificationservice.controllers;

import lombok.RequiredArgsConstructor;
import org.fzl.notificationservice.entities.Notification;
import org.fzl.notificationservice.repositories.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;

    // ADVISOR: Retrieve all notifications
    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public ResponseEntity<List<Notification>> getAllNotifications() {
        return ResponseEntity.ok(notificationRepository.findAll());
    }

    // CLIENT: Retrieve only their own notifications
    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<List<Notification>> getClientNotifications(
            @PathVariable Long clientId,
            @AuthenticationPrincipal Jwt jwt) {

        Long authenticatedClientId = getClientId(jwt);

        return ResponseEntity.ok(
                notificationRepository.findByClientIdOrderByCreatedAtDesc(
                        authenticatedClientId
                )
        );
    }

    // CLIENT: Retrieve their own notification; ADVISOR: Retrieve any notification
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public ResponseEntity<Notification> getNotificationById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        return notificationRepository.findById(id)
                .map(notification -> {
                    if (hasRole(authentication, "ADVISOR")) {
                        return ResponseEntity.ok(notification);
                    }

                    Long authenticatedClientId = getClientId(jwt);

                    if (!notification.getClientId().equals(authenticatedClientId)) {
                        return ResponseEntity.notFound().<Notification>build();
                    }

                    return ResponseEntity.ok(notification);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // CLIENT: Count only their own notifications
    @GetMapping("/client/{clientId}/count")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Long> countClientNotifications(
            @PathVariable Long clientId,
            @AuthenticationPrincipal Jwt jwt) {

        Long authenticatedClientId = getClientId(jwt);

        return ResponseEntity.ok(
                notificationRepository.countByClientId(authenticatedClientId)
        );
    }

    private Long getClientId(Jwt jwt) {
        Object clientId = jwt.getClaim("clientId");

        if (clientId instanceof Number number) {
            return number.longValue();
        }

        if (clientId instanceof String value) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException ignored) {
                // Invalid claim
            }
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Authenticated user has no valid clientId"
        );
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_" + role));
    }
}
