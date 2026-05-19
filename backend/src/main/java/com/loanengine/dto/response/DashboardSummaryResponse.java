package com.loanengine.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class DashboardSummaryResponse {
    private long totalApplications;
    private long pendingReview;
    private long approvedToday;
    private long rejectedToday;
    private double approvalRatePct;
    private double averageRiskScore;
    private Map<String, Long> byStatus;
    private Map<String, Long> byLoanType;
    private Map<String, Long> byRiskBand;
    private List<TrendPoint> approvalTrend;

    @Data
    @Builder
    public static class TrendPoint {
        private String date;
        private long submitted;
        private long approved;
        private long rejected;
    }
}
