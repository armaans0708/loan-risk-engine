package com.loanengine.service;

import com.loanengine.entity.AuditLog;
import com.loanengine.entity.User;
import com.loanengine.repository.AuditLogRepository;
import com.loanengine.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String entityType, UUID entityId, String action,
                    Map<String, Object> oldValues, Map<String, Object> newValues) {
        try {
            AuditLog entry = AuditLog.builder()
                    .entityType(entityType)
                    .entityId(entityId)
                    .action(action)
                    .oldValues(oldValues)
                    .newValues(newValues)
                    .build();

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String username = auth.getName();
                userRepository.findByUsername(username).ifPresent(user -> {
                    entry.setChangedBy(user.getId());
                    entry.setChangedByRole(user.getRole().name());
                });
            }

            auditLogRepository.save(entry);
        } catch (Exception e) {
            log.error("Failed to write audit log for {}/{}: {}", entityType, entityId, e.getMessage());
        }
    }
}
