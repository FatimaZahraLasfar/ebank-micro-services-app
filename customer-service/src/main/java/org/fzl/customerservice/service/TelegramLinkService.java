
package org.fzl.customerservice.service;

import lombok.RequiredArgsConstructor;
import org.fzl.customerservice.entities.Customer;
import org.fzl.customerservice.entities.TelegramLinkCode;
import org.fzl.customerservice.repository.CustomerRepository;
import org.fzl.customerservice.repository.TelegramLinkCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class TelegramLinkService {

    private final CustomerRepository customerRepository;
    private final TelegramLinkCodeRepository linkCodeRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public String generateCode(Long customerId) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));

        if (customer.getTelegramChatId() != null) {
            throw new IllegalStateException("A Telegram account is already linked");
        }

        linkCodeRepository.deleteByCustomerId(customerId);

        String code = String.format("%08d", secureRandom.nextInt(100_000_000));

        TelegramLinkCode linkCode = TelegramLinkCode.builder()
                .codeHash(hash(code))
                .customerId(customerId)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plus(5, ChronoUnit.MINUTES))
                .used(false)
                .build();

        linkCodeRepository.save(linkCode);

        return code;
    }

    @Transactional
    public Long linkTelegramAccount(String code, Long chatId) {

        if (code == null || !code.matches("\\d{8}") || chatId == null) {
            throw new IllegalArgumentException("Invalid linking information");
        }

        TelegramLinkCode linkCode = linkCodeRepository
                .findByCodeHashAndUsedFalseAndExpiresAtAfter(
                        hash(code), Instant.now()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired linking code"
                ));

        Customer customer = customerRepository.findById(linkCode.getCustomerId())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));

        if (customerRepository.existsByTelegramChatId(chatId)) {
            throw new IllegalStateException("This Telegram account is already linked");
        }

        customer.setTelegramChatId(chatId);
        linkCode.setUsed(true);

        customerRepository.save(customer);
        linkCodeRepository.save(linkCode);

        return customer.getId();
    }
    @Transactional(readOnly = true)
    public Long findCustomerIdByTelegramChatId(Long chatId) {
        if (chatId == null) {
            throw new IllegalArgumentException("Telegram chat ID is required");
        }

        return customerRepository.findByTelegramChatId(chatId)
                .map(Customer::getId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Telegram account is not linked")
                );
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8))
            );
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash linking code", e);
        }
    }
}
