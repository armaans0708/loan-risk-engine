package com.loanengine.repository;

import com.loanengine.entity.Decision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DecisionRepository extends JpaRepository<Decision, UUID> {
    List<Decision> findByApplication_IdOrderByDecidedAtDesc(UUID applicationId);
}
