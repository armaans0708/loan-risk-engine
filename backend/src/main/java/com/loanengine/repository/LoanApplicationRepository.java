package com.loanengine.repository;

import com.loanengine.entity.LoanApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, UUID> {

    Page<LoanApplication> findByStatus(LoanApplication.ApplicationStatus status, Pageable pageable);

    Page<LoanApplication> findByAssignedOfficer_Id(UUID officerId, Pageable pageable);

    @Query("SELECT la.status, COUNT(la) FROM LoanApplication la GROUP BY la.status")
    List<Object[]> countByStatus();

    @Query("SELECT la.loanType, COUNT(la) FROM LoanApplication la GROUP BY la.loanType")
    List<Object[]> countByLoanType();

    @Query("SELECT COUNT(la) FROM LoanApplication la WHERE la.status = :status")
    Long countByStatusEnum(@Param("status") LoanApplication.ApplicationStatus status);

    @Query("""
        SELECT la FROM LoanApplication la
        JOIN FETCH la.applicant a
        LEFT JOIN FETCH la.riskScores rs
        WHERE la.id = :id
        """)
    java.util.Optional<LoanApplication> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
        SELECT la FROM LoanApplication la
        JOIN la.riskScores rs
        WHERE rs.riskBand IN ('HIGH', 'VERY_HIGH')
        AND la.status = 'UNDER_REVIEW'
        ORDER BY rs.riskScore DESC
        """)
    List<LoanApplication> findHighRiskApplications();
}
