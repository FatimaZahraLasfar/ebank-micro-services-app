
package org.fzl.ebankservice.controller;

import org.fzl.ebankservice.entities.BankAccount;
import org.fzl.ebankservice.services.EbankService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/accounts")
public class EbankRestController {

    private final EbankService ebankService;

    public EbankRestController(EbankService ebankService) {
        this.ebankService = ebankService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<BankAccount> getAllBankAccounts() {
        return ebankService.getAllBankAccounts();
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public List<BankAccount> getMyBankAccounts(
            @AuthenticationPrincipal Jwt jwt) {

        Long clientId = getClientId(jwt);
        return ebankService.getBankAccountsByCustomerId(clientId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public BankAccount getBankAccountById(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        BankAccount account;

        try {
            account = ebankService.getBankAccountById(id);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Account not found");
        }

        if (hasRole(authentication, "ADVISOR")) {
            return account;
        }

        Long clientId = getClientId(jwt);

        if (account.getCustomerId() != clientId) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Account not found");
        }

        return account;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public BankAccount saveBankAccount(
            @RequestBody BankAccount bankAccount) {
        return ebankService.save(bankAccount);
    }

    private Long getClientId(Jwt jwt) {
        Object clientId = jwt.getClaim("clientId");

        if (clientId instanceof Number number) {
            return number.longValue();
        }

        if (clientId instanceof String value) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException ignored) {
                // Invalid claim
            }
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Authenticated user has no valid clientId"
        );
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority ->
                        authority.equals("ROLE_" + role));
    }
}
