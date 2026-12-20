package com.sanatan.paysa.service;

import com.sanatan.paysa.domain.entity.AuditLog;
import com.sanatan.paysa.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(String eventType, String actor, String entityType, String entityId, String details) {
        auditLogRepository.save(new AuditLog(eventType, actor, entityType, entityId, details));
    }
}
