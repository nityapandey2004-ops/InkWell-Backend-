package com.inkwell.audit.controller;

import com.inkwell.audit.dto.AuditLogRequestDTO;
import com.inkwell.audit.dto.MessageResponseDTO;
import com.inkwell.audit.entity.AuditLog;
import com.inkwell.audit.security.JwtUtil;
import com.inkwell.audit.service.AuditLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;
    private final JwtUtil jwtUtil;

    @PostMapping
    public ResponseEntity<MessageResponseDTO> create(@Valid @RequestBody AuditLogRequestDTO request) {
        AuditLog auditLog = auditLogService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponseDTO("Audit log created successfully", true, auditLog));
    }

    @GetMapping
    public ResponseEntity<?> getAll(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) {
            return forbidden();
        }
        return ResponseEntity.ok(auditLogService.getAll());
    }

    @GetMapping("/actor/{actorId}")
    public ResponseEntity<?> getByActor(@PathVariable Long actorId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) {
            return forbidden();
        }
        return ResponseEntity.ok(auditLogService.getByActor(actorId));
    }

    @GetMapping("/entity/{entityType}")
    public ResponseEntity<?> getByEntityType(@PathVariable String entityType,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) {
            return forbidden();
        }
        return ResponseEntity.ok(auditLogService.getByEntityType(entityType));
    }

    private boolean isAdmin(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        try {
            return "ADMIN".equals(jwtUtil.extractRole(authHeader.substring(7)));
        } catch (Exception e) {
            return false;
        }
    }

    private ResponseEntity<MessageResponseDTO> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new MessageResponseDTO("Only admins can view audit logs", false));
    }
}
