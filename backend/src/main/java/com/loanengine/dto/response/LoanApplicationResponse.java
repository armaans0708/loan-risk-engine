package com.loanengine.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class LoanApplicationResponse {
    private UUID id;
    private String applicationNumber;
    private String applicantName;
    private String applicantEmail;
    private String loanType;
    private BigDecimal requestedAmount;
    private Integer requestedTenureMonths;
    private String purpose;
    private String status;
    private Instant submittedAt;
    private Instant decidedAt;

    // Latest risk score summary
    private RiskSummary latestRiskScore;

    @Data
    @Builder
    public static class RiskSummary {
        private BigDecimal riskScore;
        private String riskBand;
        private String recommendation;
        private BigDecimal approvedAmount;
        private BigDecimal interestRatePct;
        private List<String> ruleFlags;
        private Instant scoredAt;
    }
}
