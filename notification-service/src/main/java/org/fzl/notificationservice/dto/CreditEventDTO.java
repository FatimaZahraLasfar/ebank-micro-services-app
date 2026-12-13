package org.fzl.notificationservice.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreditEventDTO {

    private String eventId;
    private String eventType;
    private String reference;
    private Long clientId;
    private BigDecimal amount;
    private Integer durationMonths;
    private String status;
    private Instant occurredAt;
    private String advisorId;
    private String decisionReason;
}
