package org.fzl.creditservice.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreditDecisionDTO {

    // Retained for backward compatibility.
    // The server must ignore this value and use the authenticated JWT.
    private String advisorId;

    private String reason;
}
