package com.inkwell.audit.service;

import com.inkwell.audit.dto.AuditLogRequestDTO;
import com.inkwell.audit.entity.AuditLog;

import java.util.List;

public interface AuditLogService {
    AuditLog create(AuditLogRequestDTO request);
    List<AuditLog> getAll();
    List<AuditLog> getByActor(Long actorId);
    List<AuditLog> getByEntityType(String entityType);
}
