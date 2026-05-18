package com.inkwell.auth.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AuthEntityTest {

    @Test
    void user_ShouldExposeDefaultsAndAllAccessors() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 7, 3, 30);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 5, 7, 3, 31);
        User user = new User();
        user.setUserId(1L);
        user.setUsername("nayan");
        user.setEmail("nayan@example.com");
        user.setPasswordHash("hash");
        user.setFullName("Nayan");
        user.setBio("Bio");
        user.setAvatarUrl("/avatar.png");
        user.setRole(User.Role.AUTHOR);
        user.setProvider(User.Provider.GOOGLE);
        user.setIsActive(false);
        user.setCreatedAt(createdAt);
        user.setUpdatedAt(updatedAt);

        assertEquals(1L, user.getUserId());
        assertEquals("nayan", user.getUsername());
        assertEquals("nayan@example.com", user.getEmail());
        assertEquals("hash", user.getPasswordHash());
        assertEquals("Nayan", user.getFullName());
        assertEquals("Bio", user.getBio());
        assertEquals("/avatar.png", user.getAvatarUrl());
        assertEquals(User.Role.AUTHOR, user.getRole());
        assertEquals(User.Provider.GOOGLE, user.getProvider());
        assertFalse(user.getIsActive());
        assertEquals(createdAt, user.getCreatedAt());
        assertEquals(updatedAt, user.getUpdatedAt());
    }

    @Test
    void authorFollow_ShouldExposeFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 7, 3, 35);
        AuthorFollow follow = new AuthorFollow();
        follow.setFollowId(1L);
        follow.setFollowerId(2L);
        follow.setAuthorId(3L);
        follow.setCreatedAt(createdAt);

        assertEquals(1L, follow.getFollowId());
        assertEquals(2L, follow.getFollowerId());
        assertEquals(3L, follow.getAuthorId());
        assertEquals(createdAt, follow.getCreatedAt());
    }
}
