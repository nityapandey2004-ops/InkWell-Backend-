package com.inkwell.notification.controller;

import com.inkwell.notification.client.AuditClient;
import com.inkwell.notification.dto.BulkNotificationRequestDTO;
import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.NotificationResponseDTO;
import com.inkwell.notification.security.JwtUtil;
import com.inkwell.notification.service.NotificationService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private NotificationController notificationController;

    @Test
    void sendNotification_Admin_ShouldReturnCreated() {
        String authHeader = "Bearer token";
        NotificationRequestDTO request = new NotificationRequestDTO();
        
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(notificationService.send(any())).thenReturn(new NotificationResponseDTO());

        ResponseEntity<?> response = notificationController.sendNotification(request, authHeader, null);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void sendBulk_Admin_ShouldReturnOk() {
        String authHeader = "Bearer token";
        BulkNotificationRequestDTO request = new BulkNotificationRequestDTO();
        request.setRecipientIds(Arrays.asList(1L, 2L));
        
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(jwtUtil.extractUserId(anyString())).thenReturn(10L);

        ResponseEntity<?> response = notificationController.sendBulk(request, "BROADCAST", authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(notificationService).sendBulk(anyList(), any(), any(), eq("BROADCAST"));
        verify(auditClient).createAuditLog(any());
    }

    @Test
    void getByRecipient_Self_ShouldReturnList() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(notificationService.getByRecipient(1L)).thenReturn(Arrays.asList(new NotificationResponseDTO()));

        ResponseEntity<?> response = notificationController.getByRecipient(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = (List<?>) response.getBody();
        assertEquals(1, body.size());
    }

    @Test
    void getUnreadCount_Self_ShouldReturnCount() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(notificationService.getUnreadCount(1L)).thenReturn(5);

        ResponseEntity<?> response = notificationController.getUnreadCount(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void markAsRead_Self_ShouldReturnOk() {
        String authHeader = "Bearer token";
        NotificationResponseDTO notification = new NotificationResponseDTO();
        notification.setRecipientId(1L);
        
        when(notificationService.getById(1L)).thenReturn(notification);
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);

        ResponseEntity<?> response = notificationController.markAsRead(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(notificationService).markAsRead(1L);
    }

    @Test
    void deleteRead_Self_ShouldReturnOk() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);

        ResponseEntity<?> response = notificationController.deleteRead(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(notificationService).deleteRead(1L);
    }
}
