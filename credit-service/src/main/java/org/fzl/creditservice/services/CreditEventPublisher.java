package org.fzl.creditservice.services;

import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.events.CreditEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreditEventPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(CreditEventPublisher.class);

    private static final String TOPIC = "credit-events";

    private final KafkaTemplate<String, CreditEvent> kafkaTemplate;

    @org.springframework.transaction.event.TransactionalEventListener(
            phase = org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {

        kafkaTemplate.send(
                TOPIC,
                event.getReference(),
                event
        ).whenComplete((result, exception) -> {

            if (exception != null) {
                log.error(
                        "Failed to publish credit event: {}",
                        event.getEventId(),
                        exception
                );
            } else {
                log.info(
                        "Credit event published: {} to partition {}",
                        event.getEventId(),
                        result.getRecordMetadata().partition()
                );
            }
        });
    }
}
