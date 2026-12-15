
package org.fzl.creditservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.dto.CreditDecisionDTO;
import org.fzl.creditservice.dto.CreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.fzl.creditservice.services.CreditRequestService;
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
@RequestMapping("/api/credits")
@RequiredArgsConstructor
public class CreditRequestController {

    private final CreditRequestService creditRequestService;

    // CLIENT: Submit a request using the authenticated client's ID.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequest submitRequest(
            @Valid @RequestBody CreditRequestDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        CreditRequest request = new CreditRequest();
        request.setClientId(getClientId(jwt));
        request.setAmount(dto.getAmount());
        request.setDurationMonths(dto.getDurationMonths());

        return creditRequestService.submitRequest(request);
    }

    // ADVISOR: Retrieve all requests.
    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> getAllRequests() {
        return creditRequestService.getAllRequests();
    }

    // CLIENT: Retrieve only their own requests.
    // /my is the preferred endpoint.
    // The old /client/{clientId} endpoint is retained for compatibility,
    // but the supplied clientId is deliberately ignored.
    @GetMapping({"/my", "/client/{clientId}"})
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> getMyRequests(
            @PathVariable(required = false) Long clientId,
            @AuthenticationPrincipal Jwt jwt) {

        return creditRequestService.getRequestsByClient(getClientId(jwt));
    }

    // CLIENT: Retrieve own request.
    // ADVISOR: Retrieve any request.
    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public CreditRequest getRequestByReference(
            @PathVariable String reference,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        CreditRequest request =
                creditRequestService.getRequestByReference(reference);

        boolean isAdvisor = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADVISOR"::equals);

        if (!isAdvisor) {
            Long authenticatedClientId = getClientId(jwt);

            if (!authenticatedClientId.equals(request.getClientId())) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credit request not found"
                );
            }
        }

        return request;
    }

    // ADVISOR: Retrieve requests by status.
    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> getRequestsByStatus(
            @PathVariable CreditStatus status) {

        return creditRequestService.getRequestsByStatus(status);
    }

    // ADVISOR: Accept a request.
    // Advisor identity comes from Keycloak, not the request body.
    @PutMapping("/{reference}/accept")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditRequest acceptRequest(
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        return creditRequestService.acceptRequest(
                reference,
                getAdvisorId(jwt),
                dto.getReason()
        );
    }

    // ADVISOR: Reject a request.
    @PutMapping("/{reference}/reject")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditRequest rejectRequest(
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        return creditRequestService.rejectRequest(
                reference,
                getAdvisorId(jwt),
                dto.getReason()
        );
    }

    // Extract the authenticated client's ID from the Keycloak JWT.
    private Long getClientId(Jwt jwt) {

        Object clientIdClaim = jwt.getClaim("clientId");

        try {
            if (clientIdClaim instanceof Number number) {
                return number.longValue();
            }

            if (clientIdClaim instanceof String value) {
                return Long.parseLong(value);
            }
        } catch (NumberFormatException ignored) {
            // Handled below.
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Authenticated user has no valid clientId"
        );
    }

    // Extract the authenticated advisor's username from Keycloak.
    private String getAdvisorId(Jwt jwt) {

        String username = jwt.getClaimAsString("preferred_username");

        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Advisor identity is missing"
            );
        }

        return username;
    }
}
