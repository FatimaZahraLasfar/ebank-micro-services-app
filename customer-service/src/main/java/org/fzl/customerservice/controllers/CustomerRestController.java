
package org.fzl.customerservice.controllers;

import org.fzl.customerservice.entities.Customer;
import org.fzl.customerservice.service.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@RestController
public class CustomerRestController {
    @Value("${app.internal.token}")
    private String internalToken;
    private final CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }
    @GetMapping("/internal/customers/{id}")
    public ResponseEntity<Customer> getInternalCustomer(
            @PathVariable Long id,
            @RequestHeader(value = "X-Internal-Token", required = false)
            String suppliedToken) {

        if (!isValidInternalToken(suppliedToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            return ResponseEntity.ok(customerService.findCustomerById(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private boolean isValidInternalToken(String suppliedToken) {
        if (suppliedToken == null || internalToken == null
                || internalToken.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                internalToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8)
        );
    }
    @GetMapping("/customers")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<Customer> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    @GetMapping("/customers/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public Customer findCustomerById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        if (hasRole(authentication, "ADVISOR")) {
            return customerService.findCustomerById(id);
        }

        Long authenticatedClientId = getClientId(jwt);

        if (!authenticatedClientId.equals(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found"
            );
        }

        return customerService.findCustomerById(authenticatedClientId);
    }

    @PostMapping("/customers")
    @PreAuthorize("hasRole('ADMIN')")
    public Customer saveCustomer(@RequestBody Customer customer) {
        return customerService.saveCustomer(customer);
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
                .anyMatch(authority -> authority.equals("ROLE_" + role));
    }
}
