
package org.fzl.notificationservice.services;

import org.fzl.notificationservice.dto.CreditEventDTO;
import org.fzl.notificationservice.entities.Notification;
import org.fzl.notificationservice.repositories.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTests {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationPersistenceService persistenceService;

    @InjectMocks
    private NotificationService notificationService;

    private CreditEventDTO createEvent(String eventType) {
        return new CreditEventDTO(
                "event-123",
                eventType,
                "CR-123",
                1L,
                new BigDecimal("50000"),
                24,
                "PENDING",
                null,
                null,
                null
        );
    }

    @Test
    void shouldSaveNotificationWhenCreditRequestIsSubmitted() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_SUBMITTED");

        when(notificationRepository.existsByEventId("event-123"))
                .thenReturn(false);

        notificationService.processCreditEvent(event);

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(persistenceService).save(captor.capture());

        Notification saved = captor.getValue();

        assertEquals("event-123", saved.getEventId());
        assertEquals("CR-123", saved.getReference());
        assertEquals(1L, saved.getClientId());
        assertEquals("Credit request submitted", saved.getTitle());
        assertTrue(saved.getMessage().contains("CR-123"));
    }

    @Test
    void shouldIgnoreDuplicateEvent() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_SUBMITTED");

        when(notificationRepository.existsByEventId("event-123"))
                .thenReturn(true);

        notificationService.processCreditEvent(event);

        verify(notificationRepository).existsByEventId("event-123");
        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldRejectNullEvent() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processCreditEvent(null)
        );

        verifyNoInteractions(notificationRepository, persistenceService);
    }

    @Test
    void shouldRejectMissingEventId() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_SUBMITTED");
        event.setEventId(" ");

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processCreditEvent(event)
        );

        verifyNoInteractions(notificationRepository, persistenceService);
    }

    @Test
    void shouldRejectInvalidClientId() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_SUBMITTED");
        event.setClientId(0L);

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processCreditEvent(event)
        );

        verifyNoInteractions(notificationRepository, persistenceService);
    }

    @Test
    void shouldRejectMissingReference() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_SUBMITTED");
        event.setReference(" ");

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processCreditEvent(event)
        );

        verifyNoInteractions(notificationRepository, persistenceService);
    }

    @Test
    void shouldRejectUnsupportedEventType() {
        CreditEventDTO event = createEvent("UNKNOWN_EVENT");

        when(notificationRepository.existsByEventId("event-123"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processCreditEvent(event)
        );

        verify(notificationRepository).existsByEventId("event-123");
        verifyNoInteractions(persistenceService);
    }

    @Test
    void shouldIgnoreConcurrentDuplicateDetectedByDatabase() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_SUBMITTED");

        when(notificationRepository.existsByEventId("event-123"))
                .thenReturn(false);

        doThrow(new DataIntegrityViolationException("Duplicate event"))
                .when(persistenceService)
                .save(any(Notification.class));

        assertDoesNotThrow(
                () -> notificationService.processCreditEvent(event)
        );

        verify(persistenceService).save(any(Notification.class));
    }

    @Test
    void shouldIncludeRejectionReasonInNotification() {
        CreditEventDTO event = createEvent("CREDIT_REQUEST_REJECTED");
        event.setDecisionReason("Insufficient income");

        when(notificationRepository.existsByEventId("event-123"))
                .thenReturn(false);

        notificationService.processCreditEvent(event);

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(persistenceService).save(captor.capture());

        assertTrue(
                captor.getValue().getMessage().contains("Insufficient income")
        );
        assertEquals(
                "Credit request rejected",
                captor.getValue().getTitle()
        );
    }
}
