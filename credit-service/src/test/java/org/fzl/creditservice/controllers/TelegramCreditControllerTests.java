
package org.fzl.creditservice.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fzl.creditservice.dto.TelegramCreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.services.TelegramCreditSubmissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TelegramCreditControllerTests {

    private MockMvc mockMvc;
    private TelegramCreditSubmissionService submissionService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        submissionService = mock(TelegramCreditSubmissionService.class);
        objectMapper = new ObjectMapper();

        TelegramCreditController controller =
                new TelegramCreditController(submissionService);

        ReflectionTestUtils.setField(
                controller,
                "internalToken",
                "test-token"
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private TelegramCreditRequestDTO validDto() {
        return new TelegramCreditRequestDTO(
                123456789L,
                new BigDecimal("50000.00"),
                60,
                "controller-test-001"
        );
    }

    @Test
    void shouldRejectRequestWithoutInternalToken() throws Exception {
        mockMvc.perform(post("/internal/telegram/credits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submissionService);
    }

    @Test
    void shouldRejectRequestWithInvalidInternalToken() throws Exception {
        mockMvc.perform(post("/internal/telegram/credits")
                        .header("X-Internal-Token", "wrong-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submissionService);
    }

    @Test
    void shouldRejectInvalidPayload() throws Exception {
        TelegramCreditRequestDTO invalidDto =
                new TelegramCreditRequestDTO(
                        123456789L,
                        new BigDecimal("-100"),
                        0,
                        "controller-test-002"
                );

        mockMvc.perform(post("/internal/telegram/credits")
                        .header("X-Internal-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(submissionService);
    }

    @Test
    void shouldAcceptValidRequestWithInternalToken() throws Exception {
        CreditRequest expected = new CreditRequest();
        expected.setClientId(1L);
        expected.setAmount(new BigDecimal("50000.00"));
        expected.setDurationMonths(60);

        when(submissionService.submit(any(TelegramCreditRequestDTO.class)))
                .thenReturn(expected);

        mockMvc.perform(post("/internal/telegram/credits")
                        .header("X-Internal-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.amount").value(50000));

        verify(submissionService, times(1))
                .submit(any(TelegramCreditRequestDTO.class));
    }
}
