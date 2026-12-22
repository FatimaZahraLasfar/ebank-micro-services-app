package org.fzl.creditservice.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fzl.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String reference;

    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Integer durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status = CreditStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant decidedAt;

    private String advisorId;

    @Column(length = 1000)
    private String decisionReason;

    @Column(name = "telegram_submission_id", unique = true)
    private String telegramSubmissionId;

    @PrePersist
    public void prePersist() {
        if (reference == null) {
            reference = "CR-" + UUID.randomUUID().toString().toUpperCase();
        }

        if (createdAt == null) {
            createdAt = Instant.now();
        }

        if (status == null) {
            status = CreditStatus.PENDING;
        }
    }
}
