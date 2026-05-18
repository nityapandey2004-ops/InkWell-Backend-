package com.inkwell.newsletter.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SubscriberEntityTest {

    @Test
    void subscriber_ShouldExposeBuilderAccessorsAndPrePersist() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 5, 8, 3, 0);
        Subscriber subscriber = Subscriber.builder()
                .subscriberId(1L)
                .email("reader@example.com")
                .userId(2L)
                .fullName("Reader")
                .status(SubscriberStatus.ACTIVE)
                .token("token")
                .tokenExpiresAt(expiresAt)
                .preferences("java")
                .build();

        subscriber.onCreate();

        assertEquals(1L, subscriber.getSubscriberId());
        assertEquals("reader@example.com", subscriber.getEmail());
        assertEquals(2L, subscriber.getUserId());
        assertEquals("Reader", subscriber.getFullName());
        assertEquals(SubscriberStatus.ACTIVE, subscriber.getStatus());
        assertEquals("token", subscriber.getToken());
        assertEquals(expiresAt, subscriber.getTokenExpiresAt());
        assertEquals("java", subscriber.getPreferences());
        assertNotNull(subscriber.getSubscribedAt());
        assertTrue(subscriber.toString().contains("reader@example.com"));
    }

    @Test
    void subscriberOnCreate_ShouldKeepExistingSubscribedAt() {
        LocalDateTime subscribedAt = LocalDateTime.of(2026, 5, 7, 3, 10);
        Subscriber subscriber = new Subscriber();
        subscriber.setSubscribedAt(subscribedAt);

        subscriber.onCreate();

        assertEquals(subscribedAt, subscriber.getSubscribedAt());
    }
}
