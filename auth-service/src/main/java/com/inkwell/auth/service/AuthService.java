package com.inkwell.auth.service;

import com.inkwell.auth.entity.User;
import com.inkwell.auth.dto.*;
import java.util.List;

public interface AuthService {
    
    // Registration & Login
    User register(RegisterRequestDTO request);
    User login(LoginRequestDTO request);
    void logout(String token);
    String validateToken(String token);
    String refreshToken(String refreshToken);
    
    // User Details
    User getUserByUsername(String username);
    User getUserByEmail(String email);
    User getUserById(Long userId);
    
    // Profile Management
    User updateProfile(Long userId, ProfileUpdateDTO request);
    void changePassword(Long userId, ChangePasswordDTO request);
    
    // User Search
    List<User> searchUsers(String keyword);
    List<User> getAllUsers();
    
    // Account Management
    void deactivateAccount(Long userId);
    void activateAccount(Long userId);
    void deleteUser(Long userId);
    
    // Admin Functions
    User changeUserRole(Long userId, String newRole);
    void followAuthor(Long followerId, Long authorId);
    void unfollowAuthor(Long followerId, Long authorId);
    List<User> getFollowedAuthors(Long followerId);
    List<User> getFollowersOfAuthor(Long authorId);
}
