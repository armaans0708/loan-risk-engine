package com.loanengine.service;

import com.loanengine.dto.request.LoanApplicationRequest;
import com.loanengine.dto.response.LoanApplicationResponse;
import com.loanengine.entity.*;
import com.loanengine.exception.ResourceNotFoundException;
import com.loanengine.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanApplicationService {

    private final LoanApplicationRepository applicationRepository;
    private final ApplicantRepository applicantRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final RiskScoringService riskScoringService;

    @Transactional
    public LoanApplicationResponse submitApplication(LoanApplicationRequest req) {
        // Find or create applicant
        Applicant applicant = applicantRepository.findByPanNumber(req.getPanNumber())
                .orElseGet(() -> createApplicant(req));

        // Generate application number
        String appNumber = generateApplicationNumber();

        // Get assigned officer from context
        User officer = getCurrentUser().orElse(null);

        LoanApplication application = LoanApplication.builder()
                .applicationNumber(appNumber)
                .applicant(applicant)
                .loanType(LoanApplication.LoanType.valueOf(req.getLoanType().toUpperCase()))
                .requestedAmount(req.getRequestedAmount())
                .requestedTenureMonths(req.getRequestedTenureMonths())
                .purpose(req.getPurpose())
                .status(LoanApplication.ApplicationStatus.SUBMITTED)
                .assignedOfficer(officer)
                .submittedAt(Instant.now())
                .build();

        applicationRepository.save(application);

        auditService.log("APPLICATION", application.getId(), "CREATE",
                null, Map.of("applicationNumber", appNumber, "status", "SUBMITTED"));

        // Trigger async scoring
        riskScoringService.scoreApplicationAsync(application.getId());

        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public Page<LoanApplicationResponse> getApplications(Pageable pageable, String status) {
        Page<LoanApplication> page;
        if (status != null && !status.isBlank()) {
            LoanApplication.ApplicationStatus s = LoanApplication.ApplicationStatus.valueOf(status.toUpperCase());
            page = applicationRepository.findByStatus(s, pageable);
        } else {
            page = applicationRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getApplicationById(UUID id) {
        LoanApplication app = applicationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + id));
        return toResponse(app);
    }

    @Transactional
    public LoanApplicationResponse updateStatus(UUID id, String newStatus) {
        LoanApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + id));

        String oldStatus = app.getStatus().name();
        app.setStatus(LoanApplication.ApplicationStatus.valueOf(newStatus.toUpperCase()));

        if (app.getStatus() == LoanApplication.ApplicationStatus.APPROVED ||
            app.getStatus() == LoanApplication.ApplicationStatus.REJECTED) {
            app.setDecidedAt(Instant.now());
        }

        applicationRepository.save(app);
        auditService.log("APPLICATION", id, "STATUS_CHANGE",
                Map.of("status", oldStatus), Map.of("status", newStatus));
        return toResponse(app);
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> getHighRiskApplications() {
        return applicationRepository.findHighRiskApplications().stream()
                .map(this::toResponse)
                .toList();
    }

    private Applicant createApplicant(LoanApplicationRequest req) {
        Applicant applicant = Applicant.builder()
                .fullName(req.getFullName())
                .dateOfBirth(req.getDateOfBirth())
                .panNumber(req.getPanNumber().toUpperCase())
                .email(req.getEmail())
                .phone(req.getPhone())
                .addressLine1(req.getAddressLine1())
                .city(req.getCity())
                .state(req.getState())
                .pincode(req.getPincode())
                .employmentType(Applicant.EmploymentType.valueOf(req.getEmploymentType().toUpperCase()))
                .employerName(req.getEmployerName())
                .monthlyIncome(req.getMonthlyIncome())
                .yearsEmployed(req.getYearsEmployed())
                .build();

        applicantRepository.save(applicant);

        // Create credit profile
        if (req.getCreditProfile() != null) {
            CreditProfile cp = CreditProfile.builder()
                    .applicant(applicant)
                    .creditScore(req.getCreditProfile().getCreditScore())
                    .bureauName(req.getCreditProfile().getBureauName())
                    .reportDate(LocalDate.now())
                    .delinquentAccounts(req.getCreditProfile().getDelinquentAccounts())
                    .dpd30(req.getCreditProfile().getDpd30())
                    .dpd60(req.getCreditProfile().getDpd60())
                    .dpd90(req.getCreditProfile().getDpd90())
                    .creditUtilizationPct(req.getCreditProfile().getCreditUtilizationPct())
                    .enquiries6months(req.getCreditProfile().getEnquiries6months())
                    .totalOutstandingDebt(req.getCreditProfile().getTotalOutstandingDebt())
                    .build();
            applicant.setCreditProfile(cp);
        }

        // Create liabilities
        if (req.getLiabilities() != null) {
            List<ExistingLiability> liabilities = req.getLiabilities().stream()
                    .map(l -> ExistingLiability.builder()
                            .applicant(applicant)
                            .liabilityType(l.getLiabilityType())
                            .lenderName(l.getLenderName())
                            .outstandingAmount(l.getOutstandingAmount())
                            .monthlyEmi(l.getMonthlyEmi())
                            .remainingTenureMonths(l.getRemainingTenureMonths())
                            .build())
                    .toList();
            applicant.setLiabilities(liabilities);
        }

        return applicantRepository.save(applicant);
    }

    private String generateApplicationNumber() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = applicationRepository.count() + 1;
        return String.format("LA-%s-%05d", date, count);
    }

    private Optional<User> getCurrentUser() {
        try {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            return userRepository.findByUsername(username);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public LoanApplicationResponse toResponse(LoanApplication app) {
        LoanApplicationResponse.LoanApplicationResponseBuilder builder = LoanApplicationResponse.builder()
                .id(app.getId())
                .applicationNumber(app.getApplicationNumber())
                .applicantName(app.getApplicant() != null ? app.getApplicant().getFullName() : null)
                .applicantEmail(app.getApplicant() != null ? app.getApplicant().getEmail() : null)
                .loanType(app.getLoanType() != null ? app.getLoanType().name() : null)
                .requestedAmount(app.getRequestedAmount())
                .requestedTenureMonths(app.getRequestedTenureMonths())
                .purpose(app.getPurpose())
                .status(app.getStatus() != null ? app.getStatus().name() : null)
                .submittedAt(app.getSubmittedAt())
                .decidedAt(app.getDecidedAt());

        // Add latest risk score if available
        if (app.getRiskScores() != null && !app.getRiskScores().isEmpty()) {
            RiskScore latest = app.getRiskScores().stream()
                    .max(Comparator.comparing(RiskScore::getScoredAt))
                    .orElse(null);
            if (latest != null) {
                builder.latestRiskScore(LoanApplicationResponse.RiskSummary.builder()
                        .riskScore(latest.getRiskScore())
                        .riskBand(latest.getRiskBand() != null ? latest.getRiskBand().name() : null)
                        .recommendation(latest.getRecommendation() != null ? latest.getRecommendation().name() : null)
                        .approvedAmount(latest.getApprovedAmount())
                        .interestRatePct(latest.getInterestRatePct())
                        .ruleFlags(latest.getRuleFlags())
                        .scoredAt(latest.getScoredAt())
                        .build());
            }
        }
        return builder.build();
    }
}
