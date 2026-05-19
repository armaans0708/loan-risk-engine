package com.loanengine.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DecisionRequest {
    @NotBlank
    private String decision; // APPROVE, REJECT, REQUEST_MORE_INFO

    @NotBlank
    @Size(min = 10, max = 1000)
    private String decisionReason;

    @Size(max = 1000)
    private String overrideReason;
}
