package com.inkwell.auth.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthDtoTest {

    @Test
    void authResponseAndMessageResponse_ShouldExposeFields() {
        AuthResponseDTO auth = new AuthResponseDTO("ok", "token", "nayan", "ADMIN", 1L);
        auth.setMessage("done");
        auth.setToken("new-token");
        auth.setUsername("reader");
        auth.setRole("AUTHOR");
        auth.setUserId(2L);

        MessageResponseDTO message = new MessageResponseDTO("saved", true);
        MessageResponseDTO detailed = new MessageResponseDTO("saved", true, auth);
        detailed.setMessage("updated");
        detailed.setSuccess(false);
        detailed.setData(message);

        assertEquals("done", auth.getMessage());
        assertEquals("new-token", auth.getToken());
        assertEquals("reader", auth.getUsername());
        assertEquals("AUTHOR", auth.getRole());
        assertEquals(2L, auth.getUserId());
        assertEquals("saved", message.getMessage());
        assertTrue(message.isSuccess());
        assertEquals("updated", detailed.getMessage());
        assertFalse(detailed.isSuccess());
        assertEquals(message, detailed.getData());
    }

    @Test
    void requestDtos_ShouldExposeFields() {
        RegisterRequestDTO register = new RegisterRequestDTO();
        register.setUsername("nayan");
        register.setEmail("nayan@example.com");
        register.setPassword("password123");
        register.setFullName("Nayan");
        register.setRole("AUTHOR");

        LoginRequestDTO login = new LoginRequestDTO();
        login.setUsername("nayan");
        login.setPassword("password123");

        ChangePasswordDTO changePassword = new ChangePasswordDTO();
        changePassword.setOldPassword("old");
        changePassword.setNewPassword("new");

        ProfileUpdateDTO profile = new ProfileUpdateDTO();
        profile.setFullName("New Name");
        profile.setBio("Bio");
        profile.setAvatarUrl("/avatar.png");

        RefreshTokenDTO refresh = new RefreshTokenDTO();
        refresh.setToken("refresh-token");

        RoleChangeDTO role = new RoleChangeDTO();
        role.setNewRole("ADMIN");

        assertEquals("nayan", register.getUsername());
        assertEquals("nayan@example.com", register.getEmail());
        assertEquals("password123", register.getPassword());
        assertEquals("Nayan", register.getFullName());
        assertEquals("AUTHOR", register.getRole());
        assertEquals("nayan", login.getUsername());
        assertEquals("password123", login.getPassword());
        assertEquals("old", changePassword.getOldPassword());
        assertEquals("new", changePassword.getNewPassword());
        assertEquals("New Name", profile.getFullName());
        assertEquals("Bio", profile.getBio());
        assertEquals("/avatar.png", profile.getAvatarUrl());
        assertEquals("refresh-token", refresh.getToken());
        assertEquals("ADMIN", role.getNewRole());
    }

    @Test
    void auditAndSummaryDtos_ShouldExposeFields() {
        AuditLogRequestDTO audit = new AuditLogRequestDTO(
                1L, "Admin", "ADMIN", "LOGIN", "USER", "1", "details", "auth-service");

        UserSummaryDTO summary = new UserSummaryDTO();
        summary.setUserId(2L);
        summary.setUsername("reader");
        summary.setEmail("reader@example.com");
        summary.setFullName("Reader");
        summary.setAvatarUrl("/avatar.png");
        summary.setRole("READER");

        UserSummaryDTO constructed = new UserSummaryDTO(
                3L, "author", "author@example.com", "Author", "/author.png", "AUTHOR");

        assertEquals(1L, audit.getActorId());
        assertEquals("Admin", audit.getActorName());
        assertEquals("ADMIN", audit.getActorRole());
        assertEquals("LOGIN", audit.getAction());
        assertEquals("USER", audit.getEntityType());
        assertEquals("1", audit.getEntityReference());
        assertEquals("details", audit.getDetails());
        assertEquals("auth-service", audit.getSourceService());
        assertEquals(2L, summary.getUserId());
        assertEquals("reader", summary.getUsername());
        assertEquals("reader@example.com", summary.getEmail());
        assertEquals("Reader", summary.getFullName());
        assertEquals("/avatar.png", summary.getAvatarUrl());
        assertEquals("READER", summary.getRole());
        assertEquals(3L, constructed.getUserId());
        assertEquals("AUTHOR", constructed.getRole());
    }
}
