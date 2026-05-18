package com.inkwell.auth.controller;

import com.inkwell.auth.client.AuditClient;
import com.inkwell.auth.entity.User;
import com.inkwell.auth.service.AuthService;
import com.inkwell.auth.security.JwtUtil;
import com.inkwell.auth.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    
    private final AuthService authService;
    
    private final JwtUtil jwtUtil;
    private final AuditClient auditClient;

    @org.springframework.beans.factory.annotation.Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    private String extractRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractRole(authHeader.substring(7));
    }

    private Long extractUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractUserId(authHeader.substring(7));
    }

    private boolean hasInternalAccess(String serviceToken) {
        return serviceToken != null && serviceToken.equals(internalServiceToken);
    }
    
    // POST /api/auth/register
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequestDTO request) {
        User user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new AuthResponseDTO("User registered successfully", null, user.getUsername(), user.getRole().toString(), user.getUserId()));
    }
    
    // POST /api/auth/login
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO request) {
        User user = authService.login(request);
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().toString(), user.getUserId());
        return ResponseEntity.ok(new AuthResponseDTO("Login successful", token, user.getUsername(), user.getRole().toString(), user.getUserId()));
    }
    
    // POST /api/auth/logout
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        authService.logout(token);
        return ResponseEntity.ok(new MessageResponseDTO("Logout successful", true));
    }
    
    // POST /api/auth/refresh
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshTokenDTO request) {
        String newToken = authService.refreshToken(request.getToken());
        Map<String, String> response = new HashMap<>();
        response.put("token", newToken);
        return ResponseEntity.ok(response);
    }
    
    // GET /api/auth/validate
    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        String username = authService.validateToken(token);
        User user = authService.getUserByUsername(username);

        Map<String, Object> response = new HashMap<>();
        response.put("valid", true);
        response.put("username", username);
        response.put("role", user.getRole());
        return ResponseEntity.ok(response);
    }
    
    // GET /api/auth/profile
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        String username = jwtUtil.extractUsername(token);
        User user = authService.getUserByUsername(username);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getUserId());
        response.put("username", user.getUsername());
        response.put("email", user.getEmail());
        response.put("fullName", user.getFullName());
        response.put("bio", user.getBio());
        response.put("avatarUrl", user.getAvatarUrl());
        response.put("role", user.getRole());
        response.put("provider", user.getProvider());
        response.put("createdAt", user.getCreatedAt());
        return ResponseEntity.ok(response);
    }
    
    // PUT /api/auth/profile
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestHeader("Authorization") String authHeader,
                                            @RequestBody ProfileUpdateDTO request) {
        String token = authHeader.substring(7);
        String username = jwtUtil.extractUsername(token);
        User user = authService.getUserByUsername(username);
        User updated = authService.updateProfile(user.getUserId(), request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Profile updated successfully");
        response.put("userId", updated.getUserId());
        response.put("fullName", updated.getFullName());
        response.put("bio", updated.getBio());
        response.put("avatarUrl", updated.getAvatarUrl());
        return ResponseEntity.ok(response);
    }
    
    // PUT /api/auth/password
    @PutMapping("/password")
    public ResponseEntity<?> changePassword(@RequestHeader("Authorization") String authHeader,
                                             @RequestBody ChangePasswordDTO request) {
        String token = authHeader.substring(7);
        String username = jwtUtil.extractUsername(token);
        User user = authService.getUserByUsername(username);
        authService.changePassword(user.getUserId(), request);

        return ResponseEntity.ok(new MessageResponseDTO("Password changed successfully", true));
    }
    
    // GET /api/auth/search?keyword=xyz
    @GetMapping("/search")
    public ResponseEntity<?> searchUsers(@RequestHeader("Authorization") String authHeader,
                                         @RequestParam String keyword) {
        if (!"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can search users", false));
        }
        List<User> users = authService.searchUsers(keyword);
        List<Map<String, Object>> response = users.stream().map(user -> {
            Map<String, Object> map = new HashMap<>();
            map.put("userId", user.getUserId());
            map.put("username", user.getUsername());
            map.put("email", user.getEmail());
            map.put("fullName", user.getFullName());
            map.put("role", user.getRole());
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(@RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can view all users", false));
        }
        List<UserSummaryDTO> users = authService.getAllUsers().stream()
                .map(user -> new UserSummaryDTO(
                        user.getUserId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getAvatarUrl(),
                        user.getRole().name()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }
    
    // POST /api/auth/deactivate
    @PostMapping("/deactivate")
    public ResponseEntity<?> deactivateAccount(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        String username = jwtUtil.extractUsername(token);
        User user = authService.getUserByUsername(username);
        authService.deactivateAccount(user.getUserId());

        return ResponseEntity.ok(new MessageResponseDTO("Account deactivated successfully", true));
    }
    
    // PUT /api/auth/role/{userId} - Admin only
    @PutMapping("/role/{userId}")
    public ResponseEntity<?> changeUserRole(@PathVariable Long userId,
                                             @RequestHeader(value = "Authorization", required = false) String authHeader,
                                             @RequestHeader(value = "X-Service-Token", required = false) String serviceToken,
                                             @RequestBody RoleChangeDTO request) {
        if (!hasInternalAccess(serviceToken) && !"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins or internal services can change user roles", false));
        }
        Long actorId = extractUserId(authHeader);
        User user = authService.changeUserRole(userId, request.getNewRole());
        logger.info("AUDIT role_change targetUserId={} newRole={}", userId, request.getNewRole());
        if (actorId != null) {
            String actorName = "Unknown";
            try {
                User actor = authService.getUserById(actorId);
                actorName = (actor.getFullName() != null && !actor.getFullName().isBlank()) 
                            ? actor.getFullName() : actor.getUsername();
            } catch (Exception e) {}

            auditClient.createAuditLog(new AuditLogRequestDTO(
                    actorId,
                    actorName,
                    "ADMIN",
                    "ROLE_CHANGE",
                    "USER",
                    String.valueOf(userId),
                    "Changed role to " + request.getNewRole(),
                    "auth-service"
            ));
        }
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Role changed successfully");
        response.put("userId", user.getUserId());
        response.put("username", user.getUsername());
        response.put("newRole", user.getRole());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/users/{userId}/suspend")
    public ResponseEntity<?> suspendUser(@PathVariable Long userId,
                                         @RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can suspend users", false));
        }
        authService.deactivateAccount(userId);
        Long actorId = extractUserId(authHeader);
        if (actorId != null) {
            String actorName = "Unknown";
            try {
                User actor = authService.getUserById(actorId);
                actorName = (actor.getFullName() != null && !actor.getFullName().isBlank()) 
                            ? actor.getFullName() : actor.getUsername();
            } catch (Exception e) {}

            auditClient.createAuditLog(new AuditLogRequestDTO(actorId, actorName, "ADMIN", "USER_SUSPEND", "USER",
                    String.valueOf(userId), "Suspended user account", "auth-service"));
        }
        return ResponseEntity.ok(new MessageResponseDTO("User suspended successfully", true));
    }

    @PutMapping("/users/{userId}/reactivate")
    public ResponseEntity<?> reactivateUser(@PathVariable Long userId,
                                            @RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can reactivate users", false));
        }
        authService.activateAccount(userId);
        Long actorId = extractUserId(authHeader);
        if (actorId != null) {
            String actorName = "Unknown";
            try {
                User actor = authService.getUserById(actorId);
                actorName = (actor.getFullName() != null && !actor.getFullName().isBlank()) 
                            ? actor.getFullName() : actor.getUsername();
            } catch (Exception e) {}

            auditClient.createAuditLog(new AuditLogRequestDTO(actorId, actorName, "ADMIN", "USER_REACTIVATE", "USER",
                    String.valueOf(userId), "Reactivated user account", "auth-service"));
        }
        return ResponseEntity.ok(new MessageResponseDTO("User reactivated successfully", true));
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long userId,
                                        @RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can delete users", false));
        }
        authService.deleteUser(userId);
        Long actorId = extractUserId(authHeader);
        if (actorId != null) {
            String actorName = "Unknown";
            try {
                User actor = authService.getUserById(actorId);
                actorName = (actor.getFullName() != null && !actor.getFullName().isBlank()) 
                            ? actor.getFullName() : actor.getUsername();
            } catch (Exception e) {}

            auditClient.createAuditLog(new AuditLogRequestDTO(actorId, actorName, "ADMIN", "USER_DELETE", "USER",
                    String.valueOf(userId), "Deleted user account", "auth-service"));
        }
        return ResponseEntity.ok(new MessageResponseDTO("User deleted successfully", true));
    }

    @PostMapping("/follow/{authorId}")
    public ResponseEntity<?> followAuthor(@PathVariable Long authorId,
                                          @RequestHeader("Authorization") String authHeader) {
        Long followerId = extractUserId(authHeader);
        if (followerId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponseDTO("Authentication required", false));
        }
        authService.followAuthor(followerId, authorId);
        return ResponseEntity.ok(new MessageResponseDTO("Author followed successfully", true));
    }

    @DeleteMapping("/follow/{authorId}")
    public ResponseEntity<?> unfollowAuthor(@PathVariable Long authorId,
                                            @RequestHeader("Authorization") String authHeader) {
        Long followerId = extractUserId(authHeader);
        if (followerId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponseDTO("Authentication required", false));
        }
        authService.unfollowAuthor(followerId, authorId);
        return ResponseEntity.ok(new MessageResponseDTO("Author unfollowed successfully", true));
    }

    @GetMapping("/following")
    public ResponseEntity<?> getFollowedAuthors(@RequestHeader("Authorization") String authHeader) {
        Long followerId = extractUserId(authHeader);
        if (followerId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponseDTO("Authentication required", false));
        }
        List<UserSummaryDTO> authors = authService.getFollowedAuthors(followerId).stream()
                .map(user -> new UserSummaryDTO(
                        user.getUserId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getAvatarUrl(),
                        user.getRole().name()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(authors);
    }

    @GetMapping("/following/{userId}")
    public ResponseEntity<?> getFollowedAuthorsForUser(@PathVariable Long userId,
                                                       @RequestHeader(value = "X-Service-Token", required = false) String serviceToken,
                                                       @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long requestingUserId = extractUserId(authHeader);
        String role = extractRole(authHeader);
        boolean isSelf = userId.equals(requestingUserId);
        if (!hasInternalAccess(serviceToken) && !"ADMIN".equals(role) && !isSelf) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only the user themselves, admins, or internal services can view following", false));
        }

        List<UserSummaryDTO> authors = authService.getFollowedAuthors(userId).stream()
                .map(user -> new UserSummaryDTO(
                        user.getUserId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getAvatarUrl(),
                        user.getRole().name()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(authors);
    }

    @GetMapping("/followers/{authorId}")
    public ResponseEntity<?> getFollowersForAuthor(@PathVariable Long authorId,
                                                   @RequestHeader(value = "X-Service-Token", required = false) String serviceToken,
                                                   @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long requestingUserId = extractUserId(authHeader);
        String role = extractRole(authHeader);
        // Allow: internal services, admins, or the author themselves
        boolean isSelf = authorId.equals(requestingUserId);
        if (!hasInternalAccess(serviceToken) && !"ADMIN".equals(role) && !isSelf) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only the author themselves, admins, or internal services can view followers", false));
        }
        List<UserSummaryDTO> followers = authService.getFollowersOfAuthor(authorId).stream()
                .map(user -> new UserSummaryDTO(
                        user.getUserId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getAvatarUrl(),
                        user.getRole().name()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(followers);
    }

    @GetMapping("/counts/{userId}")
    public ResponseEntity<?> getFollowCounts(@PathVariable Long userId) {
        long followers = authService.getFollowersOfAuthor(userId).size();
        long following = authService.getFollowedAuthors(userId).size();
        Map<String, Object> response = new HashMap<>();
        response.put("followersCount", followers);
        response.put("followingCount", following);
        return ResponseEntity.ok(response);
    }
    
    // GET /api/auth/user/{username}
    @GetMapping("/user/{username}")
    public ResponseEntity<?> getUserByUsername(@PathVariable String username) {
        User user = authService.getUserByUsername(username);
        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getUserId());
        response.put("username", user.getUsername());
        response.put("email", user.getEmail());
        response.put("fullName", user.getFullName());
        response.put("bio", user.getBio());
        response.put("avatarUrl", user.getAvatarUrl());
        response.put("role", user.getRole());
        return ResponseEntity.ok(response);
    }

    // GET /api/auth/summary/{username}
    @GetMapping("/summary/{username}")
    public ResponseEntity<UserSummaryDTO> getUserSummaryByUsername(@PathVariable String username) {
        User user = authService.getUserByUsername(username);
        return ResponseEntity.ok(new UserSummaryDTO(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getRole().name()
        ));
    }

    // GET /api/auth/id/{userId}
    @GetMapping("/id/{userId}")
    public ResponseEntity<UserSummaryDTO> getUserById(@PathVariable Long userId) {
        User user = authService.getUserById(userId);
        return ResponseEntity.ok(new UserSummaryDTO(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getRole().name()
        ));
    }

    // GET /api/auth/stats/count - Get total user count (Admin only)
    @GetMapping("/stats/count")
    public ResponseEntity<?> getUserCount(@RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(extractRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can view user count", false));
        }
        Map<String, Object> response = new HashMap<>();
        response.put("totalUsers", authService.getAllUsers().size());
        return ResponseEntity.ok(response);
    }
}
