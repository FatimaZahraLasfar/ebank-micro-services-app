package org.fzl.creditservice.services;

import org.fzl.creditservice.dto.TelegramCreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.exceptions.CreditRequestConflictException;
import org.fzl.creditservice.exceptions.CreditRequestNotFoundException;
import org.fzl.creditservice.repositories.CreditRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@ExtendWith(MockitoExtension.class)
class TelegramCreditSubmissionServiceTests {

    @Mock
    private CreditRequestService creditRequestService;

    @Mock
    private CreditRequestRepository repository;

    private TelegramCreditSubmissionService submissionService;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer.bindTo(builder).build();

        submissionService = new TelegramCreditSubmissionService(
                creditRequestService,
                repository,
                builder
        );

        ReflectionTestUtils.setField(
                submissionService, "internalToken", "test-token"
        );

        ReflectionTestUtils.setField(
                submissionService,
                "customerServiceUrl",
                "http://localhost:8056"
        );
    }

    private TelegramCreditRequestDTO createDto() {
        return new TelegramCreditRequestDTO(
                123456789L,
                new BigDecimal("50000.00"),
                60,
                "submission-test-001"
        );
    }

    private void mockLinkedCustomer() {
        mockServer.expect(requestTo(
                        "http://localhost:8056/internal/telegram/customer?chatId=123456789"
                ))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andExpect(header("X-Internal-Token", "test-token"))
                .andRespond(withSuccess(
                        "{\"customerId\":1}",
                        APPLICATION_JSON
                ));
    }

    @Test
    void shouldSubmitCreditRequestForLinkedCustomer() {
        mockLinkedCustomer();

        when(repository.findByTelegramSubmissionId(
                "submission-test-001"
        )).thenReturn(Optional.empty());

        when(creditRequestService.submitRequest(any(CreditRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreditRequest result = submissionService.submit(createDto());

        assertEquals(1L, result.getClientId());
        assertEquals(new BigDecimal("50000.00"), result.getAmount());
        assertEquals(60, result.getDurationMonths());
        assertEquals("submission-test-001", result.getTelegramSubmissionId());

        verify(creditRequestService).submitRequest(any(CreditRequest.class));
        mockServer.verify();
    }

    @Test
    void shouldReturnExistingRequestForDuplicateSubmission() {
        mockLinkedCustomer();

        CreditRequest existing = new CreditRequest();
        existing.setClientId(1L);
        existing.setAmount(new BigDecimal("50000.00"));
        existing.setDurationMonths(60);
        existing.setTelegramSubmissionId("submission-test-001");

        when(repository.findByTelegramSubmissionId(
                "submission-test-001"
        )).thenReturn(Optional.of(existing));

        CreditRequest result = submissionService.submit(createDto());

        assertSame(existing, result);

        verify(creditRequestService, never())
                .submitRequest(any(CreditRequest.class));

        mockServer.verify();
    }

    @Test
    void shouldRejectReusedSubmissionIdWithDifferentDetails() {
        mockLinkedCustomer();

        CreditRequest existing = new CreditRequest();
        existing.setClientId(1L);
        existing.setAmount(new BigDecimal("10000.00"));
        existing.setDurationMonths(60);

        when(repository.findByTelegramSubmissionId(
                "submission-test-001"
        )).thenReturn(Optional.of(existing));

        assertThrows(
                CreditRequestConflictException.class,
                () -> submissionService.submit(createDto())
        );

        verify(creditRequestService, never())
                .submitRequest(any(CreditRequest.class));

        mockServer.verify();
    }

    @Test
    void shouldRejectUnlinkedTelegramAccount() {
        mockServer.expect(requestTo(
                        "http://localhost:8056/internal/telegram/customer?chatId=123456789"
                ))
                .andRespond(withStatus(
                        org.springframework.http.HttpStatus.NOT_FOUND
                ));

        assertThrows(
                CreditRequestNotFoundException.class,
                () -> submissionService.submit(createDto())
        );

        verifyNoInteractions(repository);
        verifyNoInteractions(creditRequestService);

        mockServer.verify();
    }
}
