package org.fzl.creditservice.services;

import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.dto.TelegramCreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.exceptions.CreditRequestConflictException;
import org.fzl.creditservice.exceptions.CreditRequestNotFoundException;
import org.fzl.creditservice.repositories.CreditRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TelegramCreditSubmissionService {

    private final CreditRequestService creditRequestService;
    private final CreditRequestRepository repository;
    private final RestClient.Builder restClientBuilder;

    @Value("${app.internal.token}")
    private String internalToken;

    @Value("${app.customer-service.url:http://localhost:8056}")
    private String customerServiceUrl;

    public CreditRequest submit(TelegramCreditRequestDTO dto) {

        Long clientId = resolveClientId(dto.chatId());

        // Return the original request if this submission was already processed.
        var existing = repository.findByTelegramSubmissionId(dto.submissionId());

        if (existing.isPresent()) {
            CreditRequest previous = existing.get();

            boolean sameRequest =
                    Objects.equals(previous.getClientId(), clientId)
                            && previous.getAmount().compareTo(dto.amount()) == 0
                            && Objects.equals(
                            previous.getDurationMonths(),
                            dto.durationMonths()
                    );

            if (!sameRequest) {
                throw new CreditRequestConflictException(
                        "Submission ID was already used for a different request"
                );
            }

            return previous;
        }

        CreditRequest request = new CreditRequest();
        request.setClientId(clientId);
        request.setAmount(dto.amount());
        request.setDurationMonths(dto.durationMonths());
        request.setTelegramSubmissionId(dto.submissionId());

        return creditRequestService.submitRequest(request);
    }

    /** The identity always comes from the linked chat, never from the caller. */
    public Long resolveClientId(Long chatId) {
        // Resolve the Telegram chat ID through the trusted customer service.
        RestClient customerClient = restClientBuilder
                .baseUrl(customerServiceUrl)
                .build();

        LinkedCustomerResponse linkedCustomer;

        try {
            linkedCustomer = customerClient.get()
                    .uri("/internal/telegram/customer?chatId={chatId}", chatId)
                    .header("X-Internal-Token", internalToken)
                    .retrieve()
                    .body(LinkedCustomerResponse.class);

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new CreditRequestNotFoundException(
                        "Telegram account is not linked to a customer"
                );
            }

            throw new IllegalStateException(
                    "Customer service rejected the internal request",
                    ex
            );

        } catch (ResourceAccessException ex) {
            throw new IllegalStateException(
                    "Customer service is currently unavailable",
                    ex
            );
        }

        if (linkedCustomer == null || linkedCustomer.customerId() == null) {
            throw new CreditRequestNotFoundException(
                    "Telegram account is not linked to a customer"
            );
        }

        return linkedCustomer.customerId();
    }

    private record LinkedCustomerResponse(Long customerId) {
    }
}