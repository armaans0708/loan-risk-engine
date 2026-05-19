package com.loanengine.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanengine.dto.response.MLScoringResponse;
import com.loanengine.entity.*;
import com.loanengine.exception.ResourceNotFoundException;
import com.loanengine.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiskScoringService {

    private final WebClient mlServiceWebClient;
    private final LoanApplicationRepository applicationRepository;
    private final RiskScoreRepository riskScoreRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${ml.service.timeout-seconds:15}")
    private int timeoutSeconds;

    @Async
    @Transactional
    public void scoreApplicationAsync(UUID applicationId) {
        try {
            log.info("Starting async scoring for application: {}", applicationId);
            scoreApplication(applicationId);
        } catch (Exception e) {
            log.error("Async scoring failed for application {}: {}", applicationId, e.getMessage());
        }
    }

    @Transactional
    public RiskScore scoreApplication(UUID applicationId) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));

        // Update status to UNDER_REVIEW
        app.setStatus(LoanApplication.ApplicationStatus.UNDER_REVIEW);
        applicationRepository.save(app);

        // Build scoring payload
        Map<String, Object> payload = buildScoringPayload(app);

        try {
            // Call Python ML service
            MLScoringResponse mlResponse = mlServiceWebClient.post()
                    .uri("/score")
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(MLScoringResponse.class)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .block();

            if (mlResponse == null) {
                throw new RuntimeException("ML service returned null response");
            }

            // Persist risk score
            RiskScore riskScore = RiskScore.builder()
                    .application(app)
                    .modelVersion(mlResponse.getModelVersion() != null ? mlResponse.getModelVersion() : "v1.0")
                    .riskScore(mlResponse.getRiskScore())
                    .riskBand(RiskScore.RiskBand.valueOf(mlResponse.getRiskBand()))
                    .recommendation(RiskScore.Recommendation.valueOf(mlResponse.getRecommendation()))
                    .approvedAmount(mlResponse.getApprovedAmount())
                    .interestRatePct(mlResponse.getInterestRatePct())
                    .featureContributions(mlResponse.getFeatureContributions())
                    .ruleFlags(mlResponse.getRuleFlags())
                    .build();

            riskScoreRepository.save(riskScore);

            // Auto-decide if clear cut
            if (mlResponse.getRecommendation().equals("APPROVE") &&
                    mlResponse.getRiskScore() != null &&
                    mlResponse.getRiskScore().compareTo(new BigDecimal("0.25")) < 0) {
                app.setStatus(LoanApplication.ApplicationStatus.APPROVED);
            } else if (mlResponse.getRecommendation().equals("REJECT")) {
                app.setStatus(LoanApplication.ApplicationStatus.REJECTED);
            }
            applicationRepository.save(app);

            auditService.log("APPLICATION", applicationId, "SCORE",
                    null, Map.of(
                            "riskScore", mlResponse.getRiskScore(),
                            "riskBand", mlResponse.getRiskBand(),
                            "recommendation", mlResponse.getRecommendation()
                    ));

            log.info("Scoring complete for {}: {} / {} / {}",
                    applicationId, mlResponse.getRiskScore(),
                    mlResponse.getRiskBand(), mlResponse.getRecommendation());
            return riskScore;

        } catch (Exception e) {
            log.error("ML service call failed: {}", e.getMessage());
            // Fallback: rule-based scoring
            return applyFallbackScoring(app);
        }
    }

    private Map<String, Object> buildScoringPayload(LoanApplication app) {
        Applicant applicant = app.getApplicant();
        CreditProfile cp = applicant != null ? applicant.getCreditProfile() : null;
        List<ExistingLiability> liabilities = applicant != null && applicant.getLiabilities() != null
                ? applicant.getLiabilities() : List.of();

        Map<String, Object> payload = new HashMap<>();
        payload.put("application_id", app.getId().toString());
        payload.put("loan_type", app.getLoanType().name());
        payload.put("requested_amount", app.getRequestedAmount());
        payload.put("requested_tenure_months", app.getRequestedTenureMonths());

        if (applicant != null) {
            payload.put("monthly_income", applicant.getMonthlyIncome());
            payload.put("employment_type", applicant.getEmploymentType().name());
            payload.put("years_employed", applicant.getYearsEmployed());
            // Calculate age
            if (applicant.getDateOfBirth() != null) {
                long age = java.time.temporal.ChronoUnit.YEARS.between(
                        applicant.getDateOfBirth(), java.time.LocalDate.now());
                payload.put("applicant_age", age);
            }
        }

        if (cp != null) {
            Map<String, Object> creditData = new HashMap<>();
            creditData.put("credit_score", cp.getCreditScore());
            creditData.put("bureau_name", cp.getBureauName());
            creditData.put("delinquent_accounts", cp.getDelinquentAccounts());
            creditData.put("dpd_30", cp.getDpd30());
            creditData.put("dpd_60", cp.getDpd60());
            creditData.put("dpd_90", cp.getDpd90());
            creditData.put("credit_utilization_pct", cp.getCreditUtilizationPct());
            creditData.put("enquiries_6months", cp.getEnquiries6months());
            creditData.put("total_outstanding_debt", cp.getTotalOutstandingDebt());
            payload.put("credit_profile", creditData);
        }

        List<Map<String, Object>> liabilityData = liabilities.stream()
                .map(l -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("liability_type", l.getLiabilityType());
                    m.put("outstanding_amount", l.getOutstandingAmount());
                    m.put("monthly_emi", l.getMonthlyEmi());
                    return m;
                }).toList();
        payload.put("existing_liabilities", liabilityData);

        return payload;
    }

    private RiskScore applyFallbackScoring(LoanApplication app) {
        log.warn("Applying fallback rule-based scoring for application: {}", app.getId());
        Applicant applicant = app.getApplicant();
        CreditProfile cp = applicant != null ? applicant.getCreditProfile() : null;

        BigDecimal riskScore = new BigDecimal("0.5");
        RiskScore.RiskBand band = RiskScore.RiskBand.MEDIUM;
        RiskScore.Recommendation recommendation = RiskScore.Recommendation.REVIEW;
        List<String> flags = new ArrayList<>(List.of("FALLBACK_SCORING"));

        if (cp != null) {
            if (cp.getCreditScore() < 600) {
                riskScore = new BigDecimal("0.85");
                band = RiskScore.RiskBand.VERY_HIGH;
                recommendation = RiskScore.Recommendation.REJECT;
                flags.add("LOW_CREDIT_SCORE");
            } else if (cp.getCreditScore() >= 750) {
                riskScore = new BigDecimal("0.20");
                band = RiskScore.RiskBand.LOW;
                recommendation = RiskScore.Recommendation.APPROVE;
            }
        }

        RiskScore rs = RiskScore.builder()
                .application(app)
                .modelVersion("fallback-v1.0")
                .riskScore(riskScore)
                .riskBand(band)
                .recommendation(recommendation)
                .ruleFlags(flags)
                .build();

        return riskScoreRepository.save(rs);
    }
}
