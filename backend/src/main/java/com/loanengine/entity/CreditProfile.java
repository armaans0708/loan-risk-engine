package com.loanengine.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "credit_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    private Applicant applicant;

    @Column(name = "credit_score", nullable = false)
    private Integer creditScore;

    @Column(name = "bureau_name", nullable = false, length = 50)
    private String bureauName = "CIBIL";

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "total_accounts")
    private Integer totalAccounts = 0;

    @Column(name = "active_accounts")
    private Integer activeAccounts = 0;

    @Column(name = "delinquent_accounts")
    private Integer delinquentAccounts = 0;

    @Column(name = "total_outstanding_debt", precision = 15, scale = 2)
    private BigDecimal totalOutstandingDebt = BigDecimal.ZERO;

    @Column(name = "credit_utilization_pct", precision = 5, scale = 2)
    private BigDecimal creditUtilizationPct = BigDecimal.ZERO;

    @Column(name = "dpd_30")
    private Integer dpd30 = 0;

    @Column(name = "dpd_60")
    private Integer dpd60 = 0;

    @Column(name = "dpd_90")
    private Integer dpd90 = 0;

    @Column(name = "enquiries_6months")
    private Integer enquiries6months = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
