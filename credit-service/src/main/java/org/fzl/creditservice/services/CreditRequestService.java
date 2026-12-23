
package org.fzl.creditservice.services;

import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.dto.AdvisorStatisticsDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.fzl.creditservice.events.CreditEvent;
import org.fzl.creditservice.exceptions.CreditRequestConflictException;
import org.fzl.creditservice.exceptions.CreditRequestNotFoundException;
import org.fzl.creditservice.exceptions.InvalidCreditRequestException;
import org.fzl.creditservice.repositories.CreditRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CreditRequestService {

    private final CreditRequestRepository repository;
    private final OutboxService outboxService;

    private CreditEvent createEvent(
            CreditRequest request,
            String eventType
    ) {
        CreditEvent event = new CreditEvent();

        event.setEventId(UUID.randomUUID().toString());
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

        outboxService.saveEvent(
                createEvent(savedRequest, "CREDIT_REQUEST_SUBMITTED")
        );

        return savedRequest;
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> getAllRequests() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> getRequestsByClient(Long clientId) {
        return repository.findByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public CreditRequest getRequestByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() ->
                        new CreditRequestNotFoundException(
                                "Credit request not found: " + reference
                        )
                );
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> getRequestsByStatus(CreditStatus status) {
        return repository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> getRequestsForAdvisor(
            Instant submissionStart,
            Instant submissionEnd,
            Instant decisionStart,
            Instant decisionEnd
    ) {
        validateDateRange(submissionStart, submissionEnd, "submission");
        validateDateRange(decisionStart, decisionEnd, "decision");

        return repository.findForAdvisor(
                submissionStart,
                submissionEnd,
                decisionStart,
                decisionEnd
        );
    }

    @Transactional(readOnly = true)
    public AdvisorStatisticsDTO getAdvisorStatistics(
            Instant submissionStart,
            Instant submissionEnd,
            Instant decisionStart,
            Instant decisionEnd
    ) {
        List<CreditRequest> requests = getRequestsForAdvisor(
                submissionStart,
                submissionEnd,
                decisionStart,
                decisionEnd
        );

        long pending = requests.stream()
                .filter(r -> r.getStatus() == CreditStatus.PENDING)
                .count();

        long accepted = requests.stream()
                .filter(r -> r.getStatus() == CreditStatus.ACCEPTED)
                .count();

        long rejected = requests.stream()
                .filter(r -> r.getStatus() == CreditStatus.REJECTED)
                .count();

        List<CreditRequest> processedRequests = requests.stream()
                .filter(r -> r.getDecidedAt() != null)
                .toList();

        double averageProcessingTimeHours = processedRequests.stream()
                .mapToLong(r -> Duration.between(
                        r.getCreatedAt(),
                        r.getDecidedAt()
                ).toSeconds())
                .average()
                .orElse(0.0) / 3600.0;

        return new AdvisorStatisticsDTO(
                requests.size(),
                pending,
                accepted,
                rejected,
                processedRequests.size(),
                averageProcessingTimeHours
        );
    }

    private void validateDateRange(
            Instant start,
            Instant end,
            String rangeName
    ) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new InvalidCreditRequestException(
                    "The " + rangeName + " start date must be before or equal to its end date"
            );
        }
    }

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

        if (reason == null || reason.isBlank()) {
            throw new InvalidCreditRequestException("A decision reason is required");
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

        outboxService.saveEvent(createEvent(savedRequest, eventType));

        return savedRequest;
    }
}
