package com.loanengine.repository;

import com.loanengine.entity.Applicant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ApplicantRepository extends JpaRepository<Applicant, UUID> {
    Optional<Applicant> findByPanNumber(String panNumber);
    Optional<Applicant> findByEmail(String email);
    boolean existsByPanNumber(String panNumber);
}
