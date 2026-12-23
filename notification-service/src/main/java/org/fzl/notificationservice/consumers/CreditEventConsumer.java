package org.fzl.notificationservice.consumers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fzl.notificationservice.dto.CreditEventDTO;
import org.fzl.notificationservice.services.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreditEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "credit-events",
            groupId = "notification-service-group"
    )
    public void consume(CreditEventDTO event) {

        if (event == null) {
            throw new IllegalArgumentException("Credit event cannot be null");
        }

        log.info("Received credit event: {} - {}",
                event.getEventId(), event.getEventType());

        notificationService.processCreditEvent(event);
    }
}
