package org.fzl.creditservice.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fzl.creditservice.events.CreditEvent;
import org.fzl.creditservice.repositories.OutboxEventRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private static final String TOPIC = "credit-events";
    private static final int BATCH_SIZE = 50;

    private final OutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, CreditEvent> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        var pendingEvents =
                outboxRepository.findByStatusOrderByCreatedAtAsc(
                        "PENDING",
                        PageRequest.of(0, BATCH_SIZE)
                );

        for (var outboxEvent : pendingEvents) {

            try {
                CreditEvent event = objectMapper.readValue(
                        outboxEvent.getPayload(),
                        CreditEvent.class
                );

                kafkaTemplate.send(
                        TOPIC,
                        event.getReference(),
                        event
                ).get(10, TimeUnit.SECONDS);

                outboxEvent.setStatus("PUBLISHED");
                outboxEvent.setPublishedAt(
                        java.time.Instant.now()
                );
                outboxEvent.setLastError(null);

                outboxRepository.save(outboxEvent);

                log.info(
                        "Outbox event published: {}",
                        outboxEvent.getEventId()
                );

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                log.error("Outbox publishing interrupted");
                break;

            } catch (ExecutionException | java.util.concurrent.TimeoutException
                     | com.fasterxml.jackson.core.JsonProcessingException exception) {

                recordFailure(outboxEvent, exception);

            } catch (Exception exception) {

                recordFailure(outboxEvent, exception);
            }
        }
    }

    private void recordFailure(
            org.fzl.creditservice.entities.OutboxEvent event,
            Exception exception
    ) {
        event.setAttempts(event.getAttempts() + 1);

        String error = exception.getMessage();
        if (error == null) {
            error = exception.getClass().getSimpleName();
        }

        event.setLastError(
                error.substring(0, Math.min(error.length(), 2000))
        );

        outboxRepository.save(event);

        log.error(
                "Failed to publish outbox event {}. Attempt: {}",
                event.getEventId(),
                event.getAttempts(),
                exception
        );
    }
}
