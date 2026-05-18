package com.inkwell.auth.serviceImpl;

import com.inkwell.auth.entity.User;
import com.inkwell.auth.entity.User.Role;
import com.inkwell.auth.entity.AuthorFollow;
import com.inkwell.auth.client.NotificationClient;
import com.inkwell.auth.dto.NotificationRequestDTO;
import com.inkwell.auth.repository.AuthorFollowRepository;
import com.inkwell.auth.repository.UserRepository;
import com.inkwell.auth.service.AuthService;
import com.inkwell.auth.security.JwtUtil;
import com.inkwell.auth.dto.*;
import com.inkwell.auth.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    
    private final UserRepository userRepository;

    private final AuthorFollowRepository authorFollowRepository;

    private final NotificationClient notificationClient;
    
    private final JwtUtil jwtUtil;
    
    private final BCryptPasswordEncoder passwordEncoder;

    @Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;
    
    // Store invalidated tokens (for logout)
    private Map<String, Boolean> invalidatedTokens = new ConcurrentHashMap<>();
    
    @Override
    public User register(RegisterRequestDTO request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setRole(resolveRequestedRole(request.getRole()));
        user.setIsActive(true);

        return userRepository.save(user);
    }
    
    @Override
    public User login(LoginRequestDTO request) {
        String credential = request.getUsername();
        User user = credential != null && credential.contains("@")
                ? userRepository.findByEmail(credential)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"))
                : userRepository.findByUsername(credential)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid password");
        }
        
        if (!user.getIsActive()) {
            throw new IllegalArgumentException("Account is deactivated");
        }
        
        return user;
    }

    private Role resolveRequestedRole(String requestedRole) {
        if (requestedRole == null || requestedRole.isBlank()) {
            return Role.READER;
        }

        try {
            Role parsedRole = Role.valueOf(requestedRole.toUpperCase());
            // Prevent self-registering as ADMIN or PRO via registration
            if (parsedRole == Role.ADMIN || parsedRole == Role.PRO) {
                return Role.READER;
            }
            return parsedRole;
        } catch (IllegalArgumentException exception) {
            return Role.READER;
        }
    }
    
    @Override
    public void logout(String token) {
        // Invalidate the token
        invalidatedTokens.put(token, true);
    }
    
    @Override
    public String validateToken(String token) {
        if (invalidatedTokens.containsKey(token)) {
            throw new IllegalArgumentException("Token has been invalidated");
        }
        if (jwtUtil.validateToken(token)) {
            return jwtUtil.extractUsername(token);
        }
        throw new IllegalArgumentException("Invalid or expired token");
    }
    
    @Override
    public String refreshToken(String refreshToken) {
        if (jwtUtil.validateToken(refreshToken)) {
            String username = jwtUtil.extractUsername(refreshToken);
            User user = getUserByUsername(username);
            return jwtUtil.generateToken(username, user.getRole().name(), user.getUserId());
        }
        throw new IllegalArgumentException("Invalid refresh token");
    }
    
    @Override
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
    
    @Override
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
    
    @Override
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
    
    @Override
    public User updateProfile(Long userId, ProfileUpdateDTO request) {
        User user = getUserById(userId);
        
        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(request.getAvatarUrl());
        }
        user.setUpdatedAt(LocalDateTime.now());
        
        return userRepository.save(user);
    }
    
    @Override
    public void changePassword(Long userId, ChangePasswordDTO request) {
        User user = getUserById(userId);
        
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Old password is incorrect");
        }
        
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }
    
    @Override
    public List<User> searchUsers(String keyword) {
        return userRepository.searchByUsername(keyword);
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
    
    @Override
    public void deactivateAccount(Long userId) {
        User user = getUserById(userId);
        user.setIsActive(false);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }
    
    @Override
    public void activateAccount(Long userId) {
        User user = getUserById(userId);
        user.setIsActive(true);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    @Override
    public void deleteUser(Long userId) {
        getUserById(userId);
        authorFollowRepository.deleteAll(authorFollowRepository.findByFollowerIdOrderByCreatedAtDesc(userId));
        authorFollowRepository.deleteAll(authorFollowRepository.findByAuthorIdOrderByCreatedAtDesc(userId));
        userRepository.deleteByUserId(userId);
    }
    
    @Override
    public User changeUserRole(Long userId, String newRole) {
        User user = getUserById(userId);
        
        try {
            Role role = Role.valueOf(newRole.toUpperCase());
            user.setRole(role);
            user.setUpdatedAt(LocalDateTime.now());
            return userRepository.save(user);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid role. Allowed: READER, PRO, AUTHOR, ADMIN");
        }
    }

    @Override
    public void followAuthor(Long followerId, Long authorId) {
        if (followerId.equals(authorId)) {
            throw new RuntimeException("You cannot follow yourself");
        }

        User follower = getUserById(followerId);
        if (follower.getRole() == Role.READER) {
            throw new RuntimeException("Only Pro users or Authors can follow other authors. Upgrade your plan to follow.");
        }

        User author = getUserById(authorId);
        if (author.getRole() != Role.AUTHOR) {
            throw new RuntimeException("Only author accounts can be followed");
        }

        if (authorFollowRepository.existsByFollowerIdAndAuthorId(followerId, authorId)) {
            throw new RuntimeException("You are already following this author");
        }

        AuthorFollow follow = new AuthorFollow();
        follow.setFollowerId(followerId);
        follow.setAuthorId(authorId);
        authorFollowRepository.save(follow);
        notifyAuthorAboutFollower(follower, author);
    }

    @Override
    public void unfollowAuthor(Long followerId, Long authorId) {
        authorFollowRepository.deleteByFollowerIdAndAuthorId(followerId, authorId);
    }

    @Override
    public List<User> getFollowedAuthors(Long followerId) {
        return authorFollowRepository.findByFollowerIdOrderByCreatedAtDesc(followerId).stream()
                .map(follow -> getUserById(follow.getAuthorId()))
                .toList();
    }

    @Override
    public List<User> getFollowersOfAuthor(Long authorId) {
        return authorFollowRepository.findByAuthorIdOrderByCreatedAtDesc(authorId).stream()
                .map(follow -> getUserById(follow.getFollowerId()))
                .toList();
    }

    private void notifyAuthorAboutFollower(User follower, User author) {
        NotificationRequestDTO request = new NotificationRequestDTO();
        String followerName = displayName(follower);
        request.setRecipientId(author.getUserId());
        request.setActorId(follower.getUserId());
        request.setType("FOLLOW");
        request.setTitle("New follower");
        request.setMessage(followerName + " started following you.");
        request.setRelatedId(follower.getUserId());
        request.setRelatedType("USER");
        request.setEmailTo(author.getEmail());
        request.setEmailSubject("You have a new follower on InkWell");
        request.setEmailMessage(followerName + " started following you on InkWell.");

        try {
            notificationClient.sendNotification(internalServiceToken, request);
        } catch (Exception exception) {
            // Following should succeed even if notification delivery is temporarily unavailable.
        }
    }

    private String displayName(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }
}
