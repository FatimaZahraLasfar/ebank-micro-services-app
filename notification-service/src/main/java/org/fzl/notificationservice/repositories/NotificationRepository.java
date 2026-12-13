package org.fzl.notificationservice.repositories;

import org.fzl.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    Optional<Notification> findByEventId(String eventId);

    List<Notification> findByClientIdOrderByCreatedAtDesc(Long clientId);

    boolean existsByEventId(String eventId);

    long countByClientId(Long clientId);
}
