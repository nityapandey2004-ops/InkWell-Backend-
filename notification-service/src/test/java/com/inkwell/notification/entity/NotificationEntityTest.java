package com.inkwell.notification.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class NotificationEntityTest {

    @Test
    void notification_ShouldExposeBuilderAccessorsAndPrePersist() {
        Notification notification = Notification.builder()
                .notificationId(1L)
                .recipientId(2L)
                .actorId(3L)
                .type(NotificationType.NEW_POST)
                .title("Title")
                .message("Message")
                .relatedId(4L)
                .relatedType("POST")
                .isRead(false)
                .build();

        notification.onCreate();

        assertEquals(1L, notification.getNotificationId());
        assertEquals(2L, notification.getRecipientId());
        assertEquals(3L, notification.getActorId());
        assertEquals(NotificationType.NEW_POST, notification.getType());
        assertEquals("Title", notification.getTitle());
        assertEquals("Message", notification.getMessage());
        assertEquals(4L, notification.getRelatedId());
        assertEquals("POST", notification.getRelatedType());
        assertFalse(notification.isRead());
        assertNotNull(notification.getCreatedAt());
        assertTrue(notification.toString().contains("Title"));
    }

    @Test
    void notificationOnCreate_ShouldKeepExistingCreatedAt() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 7, 2, 45);
        Notification notification = new Notification();
        notification.setCreatedAt(createdAt);

        notification.onCreate();

        assertEquals(createdAt, notification.getCreatedAt());
    }
}
