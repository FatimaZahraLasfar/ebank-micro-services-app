package org.fzl.creditservice.services;

import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.fzl.creditservice.repositories.CreditRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.fzl.creditservice.exceptions.CreditRequestNotFoundException;
import org.fzl.creditservice.exceptions.InvalidCreditRequestException;
import org.fzl.creditservice.exceptions.CreditRequestConflictException;
import org.fzl.creditservice.events.CreditEvent;
@Service
@RequiredArgsConstructor
@Transactional
public class CreditRequestService {

    private final CreditRequestRepository repository;
    private final CreditEventPublisher eventPublisher;

    private CreditEvent createEvent(
            CreditRequest request,
            String eventType
    ) {
        CreditEvent event = new CreditEvent();

        event.setEventId(java.util.UUID.randomUUID().toString());
        event.setEventType(eventType);
        event.setReference(request.getReference());
        event.setClientId(request.getClientId());
        event.setAmount(request.getAmount());
        event.setDurationMonths(request.getDurationMonths());
        event.setStatus(request.getStatus());
        event.setOccurredAt(Instant.now());
        event.setAdvisorId(request.getAdvisorId());
        event.setDecisionReason(request.getDecisionReason());

        return event;
    }

    // Submit a new credit request
    public CreditRequest submitRequest(CreditRequest request) {

        if (request.getClientId() == null) {
            throw new InvalidCreditRequestException("Client ID is required");
        }

        if (request.getAmount() == null ||
                request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidCreditRequestException(
                    "Credit amount must be greater than zero"
            );
        }

        if (request.getDurationMonths() == null ||
                request.getDurationMonths() <= 0) {
            throw new InvalidCreditRequestException(
                    "Duration must be greater than zero"
            );
        }

        request.setId(null);
        request.setReference(null);
        request.setStatus(CreditStatus.PENDING);
        request.setCreatedAt(null);
        request.setDecidedAt(null);
        request.setAdvisorId(null);
        request.setDecisionReason(null);

        CreditRequest savedRequest = repository.save(request);

        eventPublisher.publish(
                createEvent(savedRequest, "CREDIT_REQUEST_SUBMITTED")
        );

        return savedRequest;
    }

    // Retrieve all credit requests
    @Transactional(readOnly = true)
    public List<CreditRequest> getAllRequests() {
        return repository.findAll();
    }

    // Retrieve requests belonging to one client
    @Transactional(readOnly = true)
    public List<CreditRequest> getRequestsByClient(Long clientId) {
        return repository.findByClientId(clientId);
    }

    // Retrieve a request by its reference
    @Transactional(readOnly = true)
    public CreditRequest getRequestByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() ->
                        new CreditRequestNotFoundException(
                                "Credit request not found: " + reference
                        )
                );
    }

    // Retrieve requests by status
    @Transactional(readOnly = true)
    public List<CreditRequest> getRequestsByStatus(CreditStatus status) {
        return repository.findByStatus(status);
    }

    // Accept a credit request
    public CreditRequest acceptRequest(
            String reference,
            String advisorId,
            String reason
    ) {
        return processDecision(
                reference,
                advisorId,
                CreditStatus.ACCEPTED,
                reason
        );
    }

    // Reject a credit request
    public CreditRequest rejectRequest(
            String reference,
            String advisorId,
            String reason
    ) {
        return processDecision(
                reference,
                advisorId,
                CreditStatus.REJECTED,
                reason
        );
    }

    private CreditRequest processDecision(
            String reference,
            String advisorId,
            CreditStatus decision,
            String reason
    ) {
        if (advisorId == null || advisorId.isBlank()) {
            throw new IllegalArgumentException("Advisor ID is required");
        }

        CreditRequest request = getRequestByReference(reference);

        if (request.getStatus() != CreditStatus.PENDING) {
            throw new CreditRequestConflictException(
                    "Only pending requests can be processed"
            );
        }

        request.setStatus(decision);
        request.setAdvisorId(advisorId);
        request.setDecidedAt(Instant.now());
        request.setDecisionReason(reason);

        CreditRequest savedRequest = repository.save(request);

        String eventType = decision == CreditStatus.ACCEPTED
                ? "CREDIT_REQUEST_ACCEPTED"
                : "CREDIT_REQUEST_REJECTED";

        eventPublisher.publish(createEvent(savedRequest, eventType));

        return savedRequest;
    }
}
