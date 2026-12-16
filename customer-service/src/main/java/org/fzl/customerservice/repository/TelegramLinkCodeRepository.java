package org.fzl.customerservice.repository;

import org.fzl.customerservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface TelegramLinkCodeRepository
        extends JpaRepository<TelegramLinkCode, Long> {

    Optional<TelegramLinkCode> findByCodeHashAndUsedFalseAndExpiresAtAfter(
            String codeHash,
            Instant now
    );

    void deleteByCustomerId(Long customerId);
}
