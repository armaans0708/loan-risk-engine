package com.loanengine.controller;

import com.loanengine.dto.request.DecisionRequest;
import com.loanengine.dto.request.LoanApplicationRequest;
import com.loanengine.dto.response.LoanApplicationResponse;
import com.loanengine.entity.*;
import com.loanengine.exception.ResourceNotFoundException;
import com.loanengine.repository.AuditLogRepository;
import com.loanengine.repository.DecisionRepository;
import com.loanengine.repository.LoanApplicationRepository;
import com.loanengine.repository.UserRepository;
import com.loanengine.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
@Tag(name = "Loan Applications", description = "Submit and manage loan applications")
@SecurityRequirement(name = "bearerAuth")
public class LoanApplicationController {

    private final LoanApplicationService applicationService;
    private final RiskScoringService riskScoringService;
    private final AuditService auditService;
    private final LoanApplicationRepository applicationRepository;
    private final DecisionRepository decisionRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Submit a new loan application")
    public ResponseEntity<LoanApplicationResponse> submitApplication(
            @Valid @RequestBody LoanApplicationRequest request) {
        return ResponseEntity.accepted().body(applicationService.submitApplication(request));
    }

    @GetMapping
    @Operation(summary = "List all loan applications (paginated)")
    public ResponseEntity<Page<LoanApplicationResponse>> getApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "submittedAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            @RequestParam(required = false) String status) {
        Sort sort = sortDir.equalsIgnoreCase("ASC") ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return ResponseEntity.ok(applicationService.getApplications(pageable, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get application by ID")
    public ResponseEntity<LoanApplicationResponse> getApplication(@PathVariable UUID id) {
        return ResponseEntity.ok(applicationService.getApplicationById(id));
    }

    @PostMapping("/{id}/score")
    @Operation(summary = "Trigger risk scoring for an application")
    public ResponseEntity<Void> triggerScoring(@PathVariable UUID id) {
        riskScoringService.scoreApplicationAsync(id);
        return ResponseEntity.accepted().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Update application status")
    public ResponseEntity<LoanApplicationResponse> updateStatus(
            @PathVariable UUID id,
            @RequestParam String status) {
        return ResponseEntity.ok(applicationService.updateStatus(id, status));
    }

    @PostMapping("/{id}/decide")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Submit manual decision on application")
    public ResponseEntity<Void> makeDecision(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest decisionRequest) {
        LoanApplication app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + id));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User decidedBy = userRepository.findByUsername(username).orElse(null);

        Decision decision = Decision.builder()
                .application(app)
                .decisionType("MANUAL_OVERRIDE")
                .decision(decisionRequest.getDecision())
                .decidedBy(decidedBy)
                .decisionReason(decisionRequest.getDecisionReason())
                .overrideReason(decisionRequest.getOverrideReason())
                .build();
        decisionRepository.save(decision);

        applicationService.updateStatus(id, mapDecisionToStatus(decisionRequest.getDecision()));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/audit")
    @Operation(summary = "Get audit trail for an application")
    public ResponseEntity<List<?>> getAuditTrail(@PathVariable UUID id) {
        return ResponseEntity.ok(auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc("APPLICATION", id));
    }

    @GetMapping("/high-risk")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Get high-risk applications needing review")
    public ResponseEntity<List<LoanApplicationResponse>> getHighRiskApplications() {
        return ResponseEntity.ok(applicationService.getHighRiskApplications());
    }

    private String mapDecisionToStatus(String decision) {
        return switch (decision.toUpperCase()) {
            case "APPROVE" -> "APPROVED";
            case "REJECT" -> "REJECTED";
            default -> "UNDER_REVIEW";
        };
    }
}
