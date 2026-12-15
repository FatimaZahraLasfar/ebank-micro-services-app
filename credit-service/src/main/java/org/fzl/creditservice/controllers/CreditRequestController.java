
package org.fzl.creditservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.dto.AdvisorStatisticsDTO;
import org.fzl.creditservice.dto.CreditDecisionDTO;
import org.fzl.creditservice.dto.CreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.fzl.creditservice.services.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
@RequiredArgsConstructor
public class CreditRequestController {

    private final CreditRequestService creditRequestService;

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

    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> getAllRequests() {
        return creditRequestService.getAllRequests();
    }

    @GetMapping({"/my", "/client/{clientId}"})
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> getMyRequests(
            @PathVariable(required = false) Long clientId,
            @AuthenticationPrincipal Jwt jwt) {

        return creditRequestService.getRequestsByClient(getClientId(jwt));
    }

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

    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> getRequestsByStatus(
            @PathVariable CreditStatus status) {

        return creditRequestService.getRequestsByStatus(status);
    }

    // ADVISOR: Filter requests by submission and decision periods.
    @GetMapping("/advisor/requests")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> getAdvisorRequests(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant submissionStart,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant submissionEnd,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant decisionStart,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant decisionEnd) {

        return creditRequestService.getRequestsForAdvisor(
                submissionStart,
                submissionEnd,
                decisionStart,
                decisionEnd
        );
    }

    // ADVISOR: Retrieve statistics using the same date filters.
    @GetMapping("/advisor/statistics")
    @PreAuthorize("hasRole('ADVISOR')")
    public AdvisorStatisticsDTO getAdvisorStatistics(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant submissionStart,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant submissionEnd,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant decisionStart,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant decisionEnd) {

        return creditRequestService.getAdvisorStatistics(
                submissionStart,
                submissionEnd,
                decisionStart,
                decisionEnd
        );
    }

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
