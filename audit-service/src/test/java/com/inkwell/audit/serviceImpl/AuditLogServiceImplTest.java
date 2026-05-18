package com.inkwell.audit.serviceImpl;

import com.inkwell.audit.client.AuthClient;
import com.inkwell.audit.dto.AuditLogRequestDTO;
import com.inkwell.audit.entity.AuditLog;
import com.inkwell.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private AuditLogServiceImpl auditLogService;

    private AuditLogRequestDTO requestDTO;
    private AuditLog auditLog;

    @BeforeEach
    void setUp() {
        requestDTO = new AuditLogRequestDTO();
        requestDTO.setActorId(1L);
        requestDTO.setActorRole("ADMIN");
        requestDTO.setAction("CREATE");
        requestDTO.setEntityType("POST");
        requestDTO.setEntityReference("101");
        requestDTO.setDetails("Created a new post");
        requestDTO.setSourceService("post-service");

        auditLog = new AuditLog();
        auditLog.setAuditLogId(1L);
        auditLog.setActorId(1L);
        auditLog.setActorName("John Doe");
        auditLog.setActorRole("ADMIN");
        auditLog.setAction("CREATE");
        auditLog.setEntityType("POST");
        auditLog.setEntityReference("101");
        auditLog.setSourceService("post-service");
    }

    @Test
    void create_WithActorNameProvided_ShouldSaveAndReturn() {
        requestDTO.setActorName("Jane Doe");
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> (AuditLog) i.getArgument(0));

        AuditLog result = auditLogService.create(requestDTO);

        assertNotNull(result);
        assertEquals("Jane Doe", result.getActorName());
        verify(authClient, never()).getUserById(anyLong());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    void create_WithNoActorName_ShouldFetchFromAuthClient() {
        AuthClient.UserSummaryDTO user = new AuthClient.UserSummaryDTO();
        user.setFullName("Fetched User");
        when(authClient.getUserById(1L)).thenReturn(user);
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> (AuditLog) i.getArgument(0));

        AuditLog result = auditLogService.create(requestDTO);

        assertNotNull(result);
        assertEquals("Fetched User", result.getActorName());
        verify(authClient, times(1)).getUserById(1L);
    }

    @Test
    void create_WithNoActorNameAndNoFullName_ShouldUseUsername() {
        AuthClient.UserSummaryDTO user = new AuthClient.UserSummaryDTO();
        user.setUsername("username123");
        when(authClient.getUserById(1L)).thenReturn(user);
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> (AuditLog) i.getArgument(0));

        AuditLog result = auditLogService.create(requestDTO);

        assertNotNull(result);
        assertEquals("username123", result.getActorName());
    }

    @Test
    void create_AuthClientThrowsException_ShouldUseFallbackName() {
        when(authClient.getUserById(1L)).thenThrow(new RuntimeException("Service Down"));
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> (AuditLog) i.getArgument(0));

        AuditLog result = auditLogService.create(requestDTO);

        assertNotNull(result);
        assertEquals("User #1", result.getActorName());
    }

    @Test
    void getAll_ShouldReturnListOfAuditLogs() {
        when(auditLogRepository.findAllByOrderByCreatedAtDesc()).thenReturn(Arrays.asList(auditLog));

        List<AuditLog> result = auditLogService.getAll();

        assertEquals(1, result.size());
        verify(auditLogRepository, times(1)).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void getByActor_ShouldReturnAuditLogsForActor() {
        when(auditLogRepository.findByActorIdOrderByCreatedAtDesc(1L)).thenReturn(Arrays.asList(auditLog));

        List<AuditLog> result = auditLogService.getByActor(1L);

        assertEquals(1, result.size());
        verify(auditLogRepository, times(1)).findByActorIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void getByEntityType_ShouldReturnAuditLogsForEntityType() {
        when(auditLogRepository.findByEntityTypeOrderByCreatedAtDesc("POST")).thenReturn(Arrays.asList(auditLog));

        List<AuditLog> result = auditLogService.getByEntityType("POST");

        assertEquals(1, result.size());
        verify(auditLogRepository, times(1)).findByEntityTypeOrderByCreatedAtDesc("POST");
    }
}
