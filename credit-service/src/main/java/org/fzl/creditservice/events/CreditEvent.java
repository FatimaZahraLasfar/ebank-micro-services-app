package org.fzl.creditservice.events;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fzl.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreditEvent {

    private String eventId = UUID.randomUUID().toString();

    private String eventType;

    private String reference;

    private Long clientId;

    private BigDecimal amount;

    private Integer durationMonths;

    private CreditStatus status;

    private Instant occurredAt = Instant.now();

    private String advisorId;

    private String decisionReason;
}
