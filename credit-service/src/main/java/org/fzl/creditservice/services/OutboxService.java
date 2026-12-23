package org.fzl.creditservice.services;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.entities.OutboxEvent;
import org.fzl.creditservice.events.CreditEvent;
import org.fzl.creditservice.repositories.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository outboxRepository;
    private final JsonMapper objectMapper;

    @Transactional
    public void saveEvent(CreditEvent event) {

        if (event == null || event.getEventId() == null
                || event.getEventId().isBlank()) {
            throw new IllegalArgumentException(
                    "A valid credit event is required"
            );
        }

        try {
            OutboxEvent outboxEvent = new OutboxEvent();

            outboxEvent.setEventId(event.getEventId());
            outboxEvent.setEventType(event.getEventType());
            outboxEvent.setPayload(objectMapper.writeValueAsString(event));
            outboxEvent.setStatus("PENDING");

            outboxRepository.save(outboxEvent);

        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Failed to serialize credit event: "
                            + event.getEventId(),
                    exception
            );
        }
    }
}
