package com.inkwell.audit.controller;

import com.inkwell.audit.dto.AuditLogRequestDTO;
import com.inkwell.audit.dto.MessageResponseDTO;
import com.inkwell.audit.entity.AuditLog;
import com.inkwell.audit.security.JwtUtil;
import com.inkwell.audit.service.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogControllerTest {

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuditLogController auditLogController;

    private AuditLog auditLog;
    private AuditLogRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        auditLog = new AuditLog();
        auditLog.setAuditLogId(1L);
        
        requestDTO = new AuditLogRequestDTO();
        requestDTO.setActorId(1L);
    }

    @Test
    void create_ShouldReturnCreated() {
        when(auditLogService.create(any(AuditLogRequestDTO.class))).thenReturn(auditLog);

        ResponseEntity<MessageResponseDTO> response = auditLogController.create(requestDTO);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Audit log created successfully", response.getBody().getMessage());
        verify(auditLogService, times(1)).create(requestDTO);
    }

    @Test
    void getAll_ShouldReturnOk() {
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(auditLogService.getAll()).thenReturn(Arrays.asList(auditLog));

        ResponseEntity<?> response = auditLogController.getAll("Bearer admin-token");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, ((List<?>) response.getBody()).size());
        verify(auditLogService, times(1)).getAll();
    }

    @Test
    void getByActor_ShouldReturnOk() {
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(auditLogService.getByActor(1L)).thenReturn(Arrays.asList(auditLog));

        ResponseEntity<?> response = auditLogController.getByActor(1L, "Bearer admin-token");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, ((List<?>) response.getBody()).size());
        verify(auditLogService, times(1)).getByActor(1L);
    }

    @Test
    void getByEntityType_ShouldReturnOk() {
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(auditLogService.getByEntityType("POST")).thenReturn(Arrays.asList(auditLog));

        ResponseEntity<?> response = auditLogController.getByEntityType("POST", "Bearer admin-token");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, ((List<?>) response.getBody()).size());
        verify(auditLogService, times(1)).getByEntityType("POST");
    }

    @Test
    void getAll_WithoutAdminToken_ShouldReturnForbidden() {
        ResponseEntity<?> response = auditLogController.getAll(null);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(auditLogService, never()).getAll();
    }

    @Test
    void getByActor_WithNonAdminToken_ShouldReturnForbidden() {
        when(jwtUtil.extractRole(anyString())).thenReturn("READER");

        ResponseEntity<?> response = auditLogController.getByActor(1L, "Bearer reader-token");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(auditLogService, never()).getByActor(any());
    }
}
