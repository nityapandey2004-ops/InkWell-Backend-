package com.inkwell.notification.dto;

import com.inkwell.notification.entity.NotificationType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NotificationDtoTest {

    @Test
    void userSummaryDto_ShouldExposeGeneratedMethods() {
        UserSummaryDTO dto = new UserSummaryDTO();
        dto.setUserId(1L);
        dto.setUsername("nayan");
        dto.setEmail("nayan@example.com");
        dto.setFullName("Nayan");
        dto.setAvatarUrl("/avatar.png");

        UserSummaryDTO same = new UserSummaryDTO(1L, "nayan", "nayan@example.com", "Nayan", "/avatar.png");

        assertEquals(1L, dto.getUserId());
        assertEquals("nayan", dto.getUsername());
        assertEquals("nayan@example.com", dto.getEmail());
        assertEquals("Nayan", dto.getFullName());
        assertEquals("/avatar.png", dto.getAvatarUrl());
        assertEquals(same, dto);
        assertEquals(same.hashCode(), dto.hashCode());
        assertTrue(dto.toString().contains("nayan"));
    }

    @Test
    void notificationRequestDto_ShouldExposeAllFields() {
        NotificationRequestDTO dto = new NotificationRequestDTO();
        dto.setRecipientId(1L);
        dto.setActorId(2L);
        dto.setType(NotificationType.NEW_COMMENT);
        dto.setTitle("Title");
        dto.setMessage("Message");
        dto.setRelatedId(3L);
        dto.setRelatedType("POST");
        dto.setEmailTo("reader@example.com");
        dto.setEmailSubject("Subject");
        dto.setEmailMessage("Email body");

        NotificationRequestDTO same = new NotificationRequestDTO();
        same.setRecipientId(1L);
        same.setActorId(2L);
        same.setType(NotificationType.NEW_COMMENT);
        same.setTitle("Title");
        same.setMessage("Message");
        same.setRelatedId(3L);
        same.setRelatedType("POST");
        same.setEmailTo("reader@example.com");
        same.setEmailSubject("Subject");
        same.setEmailMessage("Email body");

        assertEquals(1L, dto.getRecipientId());
        assertEquals(2L, dto.getActorId());
        assertEquals(NotificationType.NEW_COMMENT, dto.getType());
        assertEquals("Title", dto.getTitle());
        assertEquals("Message", dto.getMessage());
        assertEquals(3L, dto.getRelatedId());
        assertEquals("POST", dto.getRelatedType());
        assertEquals("reader@example.com", dto.getEmailTo());
        assertEquals("Subject", dto.getEmailSubject());
        assertEquals("Email body", dto.getEmailMessage());
        assertEquals(same, dto);
        assertEquals(same.hashCode(), dto.hashCode());
        assertTrue(dto.toString().contains("Title"));
    }

    @Test
    void responseAndMessageDtos_ShouldCoverConstructorsAndAccessors() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 7, 2, 30);
        NotificationResponseDTO response = new NotificationResponseDTO(
                10L, 1L, 2L, NotificationType.NEW_POST, "Title", "Message",
                99L, "POST", false, createdAt);

        NotificationResponseDTO copy = new NotificationResponseDTO();
        copy.setNotificationId(10L);
        copy.setRecipientId(1L);
        copy.setActorId(2L);
        copy.setType(NotificationType.NEW_POST);
        copy.setTitle("Title");
        copy.setMessage("Message");
        copy.setRelatedId(99L);
        copy.setRelatedType("POST");
        copy.setRead(false);
        copy.setCreatedAt(createdAt);

        MessageResponseDTO basic = new MessageResponseDTO("ok", true);
        MessageResponseDTO detailed = new MessageResponseDTO("ok", true, response);

        assertEquals(copy, response);
        assertEquals(copy.hashCode(), response.hashCode());
        assertTrue(response.toString().contains("NEW_POST"));
        assertEquals("ok", basic.getMessage());
        assertTrue(basic.isSuccess());
        assertNull(basic.getData());
        assertEquals(response, detailed.getData());
    }

    @Test
    void auditAndBulkDtos_ShouldExposeFields() {
        AuditLogRequestDTO audit = new AuditLogRequestDTO(
                1L, "Admin", "ADMIN", "CREATE", "NOTIFICATION", "1", "details", "notification-service");
        BulkNotificationRequestDTO bulk = new BulkNotificationRequestDTO();
        bulk.setRecipientIds(List.of(1L, 2L));
        bulk.setTitle("Title");
        bulk.setMessage("Message");

        assertEquals("Admin", audit.getActorName());
        assertEquals("ADMIN", audit.getActorRole());
        assertEquals("CREATE", audit.getAction());
        assertEquals("NOTIFICATION", audit.getEntityType());
        assertEquals("1", audit.getEntityReference());
        assertEquals("details", audit.getDetails());
        assertEquals("notification-service", audit.getSourceService());
        assertEquals(List.of(1L, 2L), bulk.getRecipientIds());
        assertEquals("Title", bulk.getTitle());
        assertEquals("Message", bulk.getMessage());
        assertTrue(bulk.toString().contains("Title"));
    }
}
