package com.inkwell.auth.controller;

import com.inkwell.auth.client.AuditClient;
import com.inkwell.auth.dto.AuthResponseDTO;
import com.inkwell.auth.dto.ChangePasswordDTO;
import com.inkwell.auth.dto.LoginRequestDTO;
import com.inkwell.auth.dto.ProfileUpdateDTO;
import com.inkwell.auth.dto.RefreshTokenDTO;
import com.inkwell.auth.dto.RegisterRequestDTO;
import com.inkwell.auth.dto.RoleChangeDTO;
import com.inkwell.auth.entity.User;
import com.inkwell.auth.entity.User.Role;
import com.inkwell.auth.service.AuthService;
import com.inkwell.auth.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private AuthController authController;

    @Test
    void register_ShouldReturnCreated() {
        RegisterRequestDTO request = new RegisterRequestDTO();
        User user = new User();
        user.setUserId(1L);
        user.setUsername("test");
        user.setRole(Role.READER);
        
        when(authService.register(any())).thenReturn(user);

        ResponseEntity<?> response = authController.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void login_ShouldReturnOkWithToken() {
        LoginRequestDTO request = new LoginRequestDTO();
        User user = new User();
        user.setUserId(1L);
        user.setUsername("test");
        user.setRole(Role.READER);
        
        when(authService.login(any())).thenReturn(user);
        when(jwtUtil.generateToken(anyString(), anyString(), anyLong())).thenReturn("token");

        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        AuthResponseDTO body = (AuthResponseDTO) response.getBody();
        assertEquals("token", body.getToken());
    }

    @Test
    void logout_ShouldReturnOk() {
        String authHeader = "Bearer token";
        
        ResponseEntity<?> response = authController.logout(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(authService).logout("token");
    }

    @Test
    void getProfile_ShouldReturnUserInfo() {
        String authHeader = "Bearer token";
        User user = new User();
        user.setUserId(1L);
        user.setUsername("test");
        user.setRole(Role.READER);
        
        when(jwtUtil.extractUsername("token")).thenReturn("test");
        when(authService.getUserByUsername("test")).thenReturn(user);

        ResponseEntity<?> response = authController.getProfile(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void changeUserRole_Admin_ShouldReturnOk() {
        String authHeader = "Bearer adminToken";
        RoleChangeDTO request = new RoleChangeDTO();
        request.setNewRole("AUTHOR");
        
        when(jwtUtil.extractRole("adminToken")).thenReturn("ADMIN");
        when(jwtUtil.extractUserId("adminToken")).thenReturn(10L);
        when(authService.changeUserRole(anyLong(), anyString())).thenReturn(new User());

        ResponseEntity<?> response = authController.changeUserRole(1L, authHeader, null, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(auditClient).createAuditLog(any());
    }

    @Test
    void followAuthor_Authenticated_ShouldReturnOk() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId("token")).thenReturn(1L);

        ResponseEntity<?> response = authController.followAuthor(2L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(authService).followAuthor(1L, 2L);
    }

    @Test
    void refreshValidateAndProfileEndpoints_ShouldReturnData() {
        RefreshTokenDTO refresh = new RefreshTokenDTO();
        refresh.setToken("old");
        User user = user(1L, "test", Role.AUTHOR);
        user.setEmail("test@example.com");
        user.setFullName("Test User");

        when(authService.refreshToken("old")).thenReturn("new");
        when(authService.validateToken("token")).thenReturn("test");
        when(authService.getUserByUsername("test")).thenReturn(user);
        when(jwtUtil.extractUsername("token")).thenReturn("test");

        ResponseEntity<?> refreshResponse = authController.refreshToken(refresh);
        ResponseEntity<?> validateResponse = authController.validateToken("Bearer token");
        ResponseEntity<?> profileResponse = authController.getProfile("Bearer token");

        assertEquals("new", ((Map<?, ?>) refreshResponse.getBody()).get("token"));
        assertEquals(HttpStatus.OK, validateResponse.getStatusCode());
        assertEquals("test@example.com", ((Map<?, ?>) profileResponse.getBody()).get("email"));
    }

    @Test
    void updateProfilePasswordAndDeactivate_ShouldDelegateToService() {
        User user = user(1L, "test", Role.READER);
        user.setFullName("Old");
        User updated = user(1L, "test", Role.READER);
        updated.setFullName("New");
        updated.setBio("Bio");
        updated.setAvatarUrl("/avatar.png");
        ProfileUpdateDTO profile = new ProfileUpdateDTO();
        ChangePasswordDTO password = new ChangePasswordDTO();

        when(jwtUtil.extractUsername("token")).thenReturn("test");
        when(authService.getUserByUsername("test")).thenReturn(user);
        when(authService.updateProfile(1L, profile)).thenReturn(updated);

        ResponseEntity<?> profileResponse = authController.updateProfile("Bearer token", profile);
        ResponseEntity<?> passwordResponse = authController.changePassword("Bearer token", password);
        ResponseEntity<?> deactivateResponse = authController.deactivateAccount("Bearer token");

        assertEquals("New", ((Map<?, ?>) profileResponse.getBody()).get("fullName"));
        assertEquals(HttpStatus.OK, passwordResponse.getStatusCode());
        assertEquals(HttpStatus.OK, deactivateResponse.getStatusCode());
        verify(authService).changePassword(1L, password);
        verify(authService).deactivateAccount(1L);
    }

    @Test
    void adminUserEndpoints_ShouldHandleAllowedAndForbidden() {
        String authHeader = "Bearer adminToken";
        User user = user(1L, "reader", Role.READER);
        when(jwtUtil.extractRole("adminToken")).thenReturn("ADMIN");
        when(authService.searchUsers("read")).thenReturn(List.of(user));
        when(authService.getAllUsers()).thenReturn(List.of(user));

        ResponseEntity<?> search = authController.searchUsers(authHeader, "read");
        ResponseEntity<?> all = authController.getAllUsers(authHeader);
        ResponseEntity<?> forbidden = authController.searchUsers(null, "read");

        assertEquals(HttpStatus.OK, search.getStatusCode());
        assertEquals(1, ((List<?>) all.getBody()).size());
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
    }

    @Test
    void accountAdminActions_ShouldAuditWhenActorExists() {
        String authHeader = "Bearer adminToken";
        User actor = user(10L, "admin", Role.ADMIN);
        actor.setFullName("Admin User");
        when(jwtUtil.extractRole("adminToken")).thenReturn("ADMIN");
        when(jwtUtil.extractUserId("adminToken")).thenReturn(10L);
        when(authService.getUserById(10L)).thenReturn(actor);

        assertEquals(HttpStatus.OK, authController.suspendUser(1L, authHeader).getStatusCode());
        assertEquals(HttpStatus.OK, authController.reactivateUser(1L, authHeader).getStatusCode());
        assertEquals(HttpStatus.OK, authController.deleteUser(1L, authHeader).getStatusCode());

        verify(authService).deactivateAccount(1L);
        verify(authService).activateAccount(1L);
        verify(authService).deleteUser(1L);
        verify(auditClient, times(3)).createAuditLog(any());
    }

    @Test
    void followEndpoints_ShouldHandleUnauthenticatedAndLists() {
        User author = user(2L, "author", Role.AUTHOR);
        when(jwtUtil.extractUserId("token")).thenReturn(1L);
        when(authService.getFollowedAuthors(1L)).thenReturn(List.of(author));

        assertEquals(HttpStatus.UNAUTHORIZED, authController.followAuthor(2L, null).getStatusCode());
        assertEquals(HttpStatus.OK, authController.unfollowAuthor(2L, "Bearer token").getStatusCode());
        ResponseEntity<?> followed = authController.getFollowedAuthors("Bearer token");

        assertEquals(1, ((List<?>) followed.getBody()).size());
        verify(authService).unfollowAuthor(1L, 2L);
    }

    @Test
    void userLookupEndpoints_ShouldReturnSummaries() {
        User user = user(1L, "reader", Role.READER);
        user.setEmail("reader@example.com");
        when(authService.getUserByUsername("reader")).thenReturn(user);
        when(authService.getUserById(1L)).thenReturn(user);

        assertEquals("reader", ((Map<?, ?>) authController.getUserByUsername("reader").getBody()).get("username"));
        assertEquals("READER", authController.getUserSummaryByUsername("reader").getBody().getRole());
        assertEquals("READER", authController.getUserById(1L).getBody().getRole());
    }

    @Test
    void followersEndpoint_ShouldAllowInternalToken() {
        ReflectionTestUtils.setField(authController, "internalServiceToken", "service-token");
        User follower = user(1L, "reader", Role.READER);
        when(authService.getFollowersOfAuthor(2L)).thenReturn(List.of(follower));

        ResponseEntity<?> response = authController.getFollowersForAuthor(2L, "service-token", null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, ((List<?>) response.getBody()).size());
    }

    private static User user(Long id, String username, Role role) {
        User user = new User();
        user.setUserId(id);
        user.setUsername(username);
        user.setRole(role);
        return user;
    }
}
