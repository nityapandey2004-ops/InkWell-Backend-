package com.inkwell.audit.serviceImpl;

import com.inkwell.audit.dto.AuditLogRequestDTO;
import com.inkwell.audit.entity.AuditLog;
import com.inkwell.audit.repository.AuditLogRepository;
import com.inkwell.audit.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final com.inkwell.audit.client.AuthClient authClient;

    @Override
    public AuditLog create(AuditLogRequestDTO request) {
        AuditLog auditLog = new AuditLog();
        auditLog.setActorId(request.getActorId());
        
        String name = request.getActorName();
        if (name == null || name.isBlank()) {
            try {
                var user = authClient.getUserById(request.getActorId());
                name = (user.getFullName() != null && !user.getFullName().isBlank()) 
                       ? user.getFullName() : user.getUsername();
            } catch (Exception e) {
                name = "User #" + request.getActorId();
            }
        }
        
        auditLog.setActorName(name);
        auditLog.setActorRole(request.getActorRole());
        auditLog.setAction(request.getAction());
        auditLog.setEntityType(request.getEntityType());
        auditLog.setEntityReference(request.getEntityReference());
        auditLog.setDetails(request.getDetails());
        auditLog.setSourceService(request.getSourceService());
        return auditLogRepository.save(auditLog);
    }

    @Override
    public List<AuditLog> getAll() {
        return auditLogRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public List<AuditLog> getByActor(Long actorId) {
        return auditLogRepository.findByActorIdOrderByCreatedAtDesc(actorId);
    }

    @Override
    public List<AuditLog> getByEntityType(String entityType) {
        return auditLogRepository.findByEntityTypeOrderByCreatedAtDesc(entityType);
    }
}
