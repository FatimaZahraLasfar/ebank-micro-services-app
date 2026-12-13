package org.fzl.notificationservice.controllers;

import lombok.RequiredArgsConstructor;
import org.fzl.notificationservice.entities.Notification;
import org.fzl.notificationservice.repositories.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;

    // Retrieve all notifications (development/testing)
    @GetMapping
    public ResponseEntity<List<Notification>> getAllNotifications() {
        return ResponseEntity.ok(notificationRepository.findAll());
    }

    // Retrieve notifications belonging to a client
    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<Notification>> getClientNotifications(
            @PathVariable Long clientId) {

        return ResponseEntity.ok(
                notificationRepository.findByClientIdOrderByCreatedAtDesc(clientId)
        );
    }

    // Retrieve one notification
    @GetMapping("/{id}")
    public ResponseEntity<Notification> getNotificationById(
            @PathVariable Long id) {

        return notificationRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Count notifications for a client
    @GetMapping("/client/{clientId}/count")
    public ResponseEntity<Long> countClientNotifications(
            @PathVariable Long clientId) {

        return ResponseEntity.ok(
                notificationRepository.countByClientId(clientId)
        );
    }
}
