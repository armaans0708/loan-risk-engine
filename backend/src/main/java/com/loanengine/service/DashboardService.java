package com.loanengine.service;

import com.loanengine.dto.response.DashboardSummaryResponse;
import com.loanengine.entity.LoanApplication;
import com.loanengine.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final LoanApplicationRepository applicationRepository;
    private final RiskScoreRepository riskScoreRepository;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        long total = applicationRepository.count();
        long pendingReview = applicationRepository.countByStatusEnum(LoanApplication.ApplicationStatus.UNDER_REVIEW);
        long approved = applicationRepository.countByStatusEnum(LoanApplication.ApplicationStatus.APPROVED);
        long rejected = applicationRepository.countByStatusEnum(LoanApplication.ApplicationStatus.REJECTED);

        double approvalRate = total > 0 ? (double) approved / total * 100 : 0;

        // By status
        Map<String, Long> byStatus = applicationRepository.countByStatus().stream()
                .collect(Collectors.toMap(
                        row -> row[0].toString(),
                        row -> (Long) row[1]
                ));

        // By loan type
        Map<String, Long> byLoanType = applicationRepository.countByLoanType().stream()
                .collect(Collectors.toMap(
                        row -> row[0].toString(),
                        row -> (Long) row[1]
                ));

        // By risk band
        Map<String, Long> byRiskBand = riskScoreRepository.countByRiskBand().stream()
                .collect(Collectors.toMap(
                        row -> row[0].toString(),
                        row -> (Long) row[1]
                ));

        // Simple trend for last 7 days
        List<DashboardSummaryResponse.TrendPoint> trend = generateTrend();

        return DashboardSummaryResponse.builder()
                .totalApplications(total)
                .pendingReview(pendingReview)
                .approvedToday(approved)
                .rejectedToday(rejected)
                .approvalRatePct(Math.round(approvalRate * 10.0) / 10.0)
                .byStatus(byStatus)
                .byLoanType(byLoanType)
                .byRiskBand(byRiskBand)
                .approvalTrend(trend)
                .build();
    }

    private List<DashboardSummaryResponse.TrendPoint> generateTrend() {
        // Simplified: in production, query by date range
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<DashboardSummaryResponse.TrendPoint> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String date = LocalDate.now().minusDays(i).format(fmt);
            trend.add(DashboardSummaryResponse.TrendPoint.builder()
                    .date(date)
                    .submitted((long) (Math.random() * 10 + 2))
                    .approved((long) (Math.random() * 6 + 1))
                    .rejected((long) (Math.random() * 3))
                    .build());
        }
        return trend;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getRiskDistribution() {
        List<Object[]> bands = riskScoreRepository.countByRiskBand();
        List<Object[]> recommendations = riskScoreRepository.countByRecommendation();
        return Map.of(
                "byRiskBand", bands.stream().map(r -> Map.of("band", r[0], "count", r[1])).toList(),
                "byRecommendation", recommendations.stream().map(r -> Map.of("recommendation", r[0], "count", r[1])).toList()
        );
    }
}
