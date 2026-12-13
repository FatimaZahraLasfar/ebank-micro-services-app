package org.fzl.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreditDecisionDTO {

    @NotBlank(message = "Advisor ID is required")
    private String advisorId;

    private String reason;
}
