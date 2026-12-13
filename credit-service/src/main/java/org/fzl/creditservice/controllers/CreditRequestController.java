package org.fzl.creditservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fzl.creditservice.dto.CreditDecisionDTO;
import org.fzl.creditservice.dto.CreditRequestDTO;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.fzl.creditservice.services.CreditRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/credits")
@RequiredArgsConstructor
public class CreditRequestController {

    private final CreditRequestService creditRequestService;

    // Submit a new credit request
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest submitRequest(
            @Valid @RequestBody CreditRequestDTO dto) {

        CreditRequest request = new CreditRequest();
        request.setClientId(dto.getClientId());
        request.setAmount(dto.getAmount());
        request.setDurationMonths(dto.getDurationMonths());

        return creditRequestService.submitRequest(request);
    }

    // Retrieve all requests (advisor operation)
    @GetMapping
    public List<CreditRequest> getAllRequests() {
        return creditRequestService.getAllRequests();
    }

    // Retrieve requests by client
    @GetMapping("/client/{clientId}")
    public List<CreditRequest> getRequestsByClient(
            @PathVariable Long clientId) {
        return creditRequestService.getRequestsByClient(clientId);
    }

    // Retrieve a request by reference
    @GetMapping("/{reference}")
    public CreditRequest getRequestByReference(
            @PathVariable String reference) {
        return creditRequestService.getRequestByReference(reference);
    }

    // Retrieve requests by status
    @GetMapping("/status/{status}")
    public List<CreditRequest> getRequestsByStatus(
            @PathVariable CreditStatus status) {
        return creditRequestService.getRequestsByStatus(status);
    }

    // Accept a request
    @PutMapping("/{reference}/accept")
    public CreditRequest acceptRequest(
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionDTO dto) {

        return creditRequestService.acceptRequest(
                reference,
                dto.getAdvisorId(),
                dto.getReason()
        );
    }

    // Reject a request
    @PutMapping("/{reference}/reject")
    public CreditRequest rejectRequest(
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionDTO dto) {

        return creditRequestService.rejectRequest(
                reference,
                dto.getAdvisorId(),
                dto.getReason()
        );
    }
}
