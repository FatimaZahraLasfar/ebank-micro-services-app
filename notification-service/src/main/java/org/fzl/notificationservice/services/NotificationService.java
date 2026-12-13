package org.fzl.notificationservice.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fzl.notificationservice.dto.CreditEventDTO;
import org.fzl.notificationservice.entities.Notification;
import org.fzl.notificationservice.repositories.NotificationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public void processCreditEvent(CreditEventDTO event) {

        if (event.getEventId() == null || event.getEventId().isBlank()) {
            throw new IllegalArgumentException("Event ID is required");
        }

        if (event.getClientId() == null || event.getReference() == null) {
            throw new IllegalArgumentException(
                    "Client ID and credit reference are required"
            );
        }

        if (notificationRepository.existsByEventId(event.getEventId())) {
            log.info("Duplicate event ignored: {}", event.getEventId());
            return;
        }

        String title;
        String message;

        switch (event.getEventType()) {

            case "CREDIT_REQUEST_ACCEPTED" -> {
                title = "Credit request accepted";
                message = "Your credit request " + event.getReference()
                        + " has been accepted.";
            }

            case "CREDIT_REQUEST_REJECTED" -> {
                title = "Credit request rejected";
                message = "Your credit request " + event.getReference()
                        + " has been rejected. Reason: "
                        + (event.getDecisionReason() == null
                        ? "No reason provided"
                        : event.getDecisionReason());
            }

            case "CREDIT_REQUEST_SUBMITTED" -> {
                title = "Credit request submitted";
                message = "Your credit request " + event.getReference()
                        + " has been successfully submitted.";
            }

            default -> {
                log.warn("Unsupported credit event type: {}", event.getEventType());
                return;
            }
        }

        Notification notification = Notification.builder()
                .eventId(event.getEventId())
                .reference(event.getReference())
                .clientId(event.getClientId())
                .eventType(event.getEventType())
                .title(title)
                .message(message)
                .build();

        try {
            notificationRepository.saveAndFlush(notification);
            log.info("Notification saved for client {} and event {}",
                    event.getClientId(), event.getEventId());

        } catch (DataIntegrityViolationException exception) {
            log.info("Duplicate event ignored by database constraint: {}",
                    event.getEventId());
        }
    }
}
