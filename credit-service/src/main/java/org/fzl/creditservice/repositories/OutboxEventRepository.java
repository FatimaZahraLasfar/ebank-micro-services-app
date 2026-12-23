package org.fzl.creditservice.repositories;

import org.fzl.creditservice.entities.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(
            String status,
            Pageable pageable
    );

    Optional<OutboxEvent> findByEventId(String eventId);

}
