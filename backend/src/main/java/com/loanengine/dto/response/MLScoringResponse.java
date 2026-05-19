package com.loanengine.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class MLScoringResponse {
    private String applicationId;
    private BigDecimal riskScore;
    private String riskBand;
    private String recommendation;
    private BigDecimal approvedAmount;
    private BigDecimal interestRatePct;
    private List<Map<String, Object>> featureContributions;
    private List<String> ruleFlags;
    private String modelVersion;
    private String scoredAt;
}
