package com.loanengine.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "existing_liabilities")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExistingLiability {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    private Applicant applicant;

    @Column(name = "liability_type", nullable = false, length = 50)
    private String liabilityType;

    @Column(name = "lender_name")
    private String lenderName;

    @Column(name = "outstanding_amount", precision = 15, scale = 2)
    private BigDecimal outstandingAmount = BigDecimal.ZERO;

    @Column(name = "monthly_emi", precision = 10, scale = 2)
    private BigDecimal monthlyEmi = BigDecimal.ZERO;

    @Column(name = "remaining_tenure_months")
    private Integer remainingTenureMonths;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
