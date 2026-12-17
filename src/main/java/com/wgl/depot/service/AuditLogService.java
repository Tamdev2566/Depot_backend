package com.wgl.depot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wgl.depot.entity.AppUser;
import com.wgl.depot.entity.AuditLog;
import com.wgl.depot.repository.AppUserRepository;
import com.wgl.depot.repository.AuditLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class AuditLogService {

    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "passwordHash", "oldPassword", "newPassword", "token", "accessToken", "secret"
    );

    private final AuditLogRepository auditRepo;
    private final AppUserRepository userRepo;
    private final ObjectMapper objectMapper;

    public AuditLogService(AuditLogRepository auditRepo, AppUserRepository userRepo, ObjectMapper objectMapper) {
        this.auditRepo = auditRepo;
        this.userRepo = userRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void log(Authentication auth, String module, String action, String entityType, String entityId, String summary) {
        logDetailed(auth, null, module, action, entityType, entityId, null, null, null, null, "SUCCESS", summary);
    }

    @Transactional
    public void logDetailed(
            Authentication auth,
            String depotName,
            String module,
            String action,
            String entityType,
            String entityId,
            Object previousObj,
            Object updatedObj,
            String reason,
            String approvalRef,
            String result,
            String summary
    ) {
        String actor = auth != null ? auth.getName() : "System";
        AppUser user = auth != null ? userRepo.findByIdentifier(actor).orElse(null) : null;
        String role = user != null ? user.getRole() : "SYSTEM";
        String resolvedDepot = depotName != null ? depotName : (user != null && user.getDepot() != null ? user.getDepot().getDepotName() : "All Depots");

        AuditLog entry = new AuditLog();
        entry.setActorUserId(user != null ? user.getUserId() : null);
        entry.setActorUsername(user != null ? user.getUserName() + " (" + user.getUserCode() + ")" : actor);
        entry.setActorRole(role);
        entry.setDepotName(resolvedDepot);
        entry.setModule(module);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setPreviousValues(sanitizeToJson(previousObj));
        entry.setUpdatedValues(sanitizeToJson(updatedObj));
        entry.setReason(reason);
        entry.setApprovalRef(approvalRef);
        entry.setResult(result != null ? result : "SUCCESS");
        entry.setSummary(summary != null ? summary : action);
        auditRepo.save(entry);
    }

    @Transactional
    public void logDirect(String username, String role, String module, String action, String entityType, String entityId, String summary) {
        AuditLog entry = new AuditLog();
        entry.setActorUsername(username != null ? username : "System");
        entry.setActorRole(role != null ? role : "SYSTEM");
        entry.setModule(module);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setResult("FAILED_LOGIN".equalsIgnoreCase(action) ? "FAILED" : "SUCCESS");
        entry.setSummary(summary);
        auditRepo.save(entry);
    }

    public List<AuditLog> recentLogs() {
        return auditRepo.findTop200ByOrderByLogIdDesc();
    }

    public List<AuditLog> searchLogs(String module, String action, String username, String startDate, String endDate) {
        LocalDate start = (startDate != null && !startDate.isBlank()) ? LocalDate.parse(startDate.substring(0, 10)) : null;
        LocalDate end = (endDate != null && !endDate.isBlank()) ? LocalDate.parse(endDate.substring(0, 10)) : null;

        return auditRepo.findTop200ByOrderByLogIdDesc().stream()
                .filter(l -> module == null || module.isBlank() || module.equalsIgnoreCase(l.getModule()))
                .filter(l -> action == null || action.isBlank() || l.getAction().toUpperCase().contains(action.trim().toUpperCase()))
                .filter(l -> username == null || username.isBlank() || l.getActorUsername().toLowerCase().contains(username.trim().toLowerCase()))
                .filter(l -> start == null || (l.getCreatedAt() != null && !l.getCreatedAt().toLocalDate().isBefore(start)))
                .filter(l -> end == null || (l.getCreatedAt() != null && !l.getCreatedAt().toLocalDate().isAfter(end)))
                .toList();
    }

    private String sanitizeToJson(Object obj) {
        if (obj == null) return null;
        try {
            if (obj instanceof String s) return s;
            @SuppressWarnings("unchecked")
            Map<String, Object> map = obj instanceof Map<?, ?> m
                    ? new LinkedHashMap<>((Map<String, Object>) m)
                    : objectMapper.convertValue(obj, Map.class);
            redactRecursive(map);
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    @SuppressWarnings("unchecked")
    private void redactRecursive(Map<String, Object> map) {
        if (map == null) return;
        for (String key : new ArrayList<>(map.keySet())) {
            boolean sensitive = SENSITIVE_KEYS.stream().anyMatch(s -> key.toLowerCase().contains(s.toLowerCase()));
            if (sensitive) {
                map.put(key, "***REDACTED***");
            } else if (map.get(key) instanceof Map<?, ?> nested) {
                redactRecursive((Map<String, Object>) nested);
            }
        }
    }
}
