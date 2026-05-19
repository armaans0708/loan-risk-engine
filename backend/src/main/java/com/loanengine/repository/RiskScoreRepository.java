package com.loanengine.repository;

import com.loanengine.entity.RiskScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RiskScoreRepository extends JpaRepository<RiskScore, UUID> {
    Optional<RiskScore> findFirstByApplication_IdOrderByScoredAtDesc(UUID applicationId);

    @Query("SELECT rs.riskBand, COUNT(rs) FROM RiskScore rs GROUP BY rs.riskBand")
    List<Object[]> countByRiskBand();

    @Query("SELECT rs.recommendation, COUNT(rs) FROM RiskScore rs GROUP BY rs.recommendation")
    List<Object[]> countByRecommendation();
}
