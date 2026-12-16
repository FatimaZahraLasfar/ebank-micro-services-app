
package org.fzl.customerservice.dto;

public record TelegramLinkResponse(
        String message,
        Long customerId
) {}
