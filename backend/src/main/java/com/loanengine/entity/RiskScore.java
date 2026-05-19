package com.loanengine.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "risk_scores")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private LoanApplication application;

    @Column(name = "model_version", nullable = false, length = 20)
    private String modelVersion = "v1.0";

    @Column(name = "risk_score", nullable = false, precision = 6, scale = 4)
    private BigDecimal riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_band", nullable = false, length = 20)
    private RiskBand riskBand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Recommendation recommendation;

    @Column(name = "approved_amount", precision = 15, scale = 2)
    private BigDecimal approvedAmount;

    @Column(name = "approved_tenure_months")
    private Integer approvedTenureMonths;

    @Column(name = "interest_rate_pct", precision = 5, scale = 2)
    private BigDecimal interestRatePct;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "feature_contributions", columnDefinition = "jsonb")
    private List<Map<String, Object>> featureContributions;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rule_flags", columnDefinition = "jsonb")
    private List<String> ruleFlags;

    @CreationTimestamp
    @Column(name = "scored_at", nullable = false, updatable = false)
    private Instant scoredAt;

    public enum RiskBand {
        LOW, MEDIUM, HIGH, VERY_HIGH
    }

    public enum Recommendation {
        APPROVE, REVIEW, REJECT
    }
}
