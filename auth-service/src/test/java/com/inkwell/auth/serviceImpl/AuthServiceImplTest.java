package com.inkwell.auth.serviceImpl;

import com.inkwell.auth.dto.LoginRequestDTO;
import com.inkwell.auth.dto.RegisterRequestDTO;
import com.inkwell.auth.entity.User;
import com.inkwell.auth.entity.User.Role;
import com.inkwell.auth.exception.ResourceNotFoundException;
import com.inkwell.auth.repository.AuthorFollowRepository;
import com.inkwell.auth.repository.UserRepository;
import com.inkwell.auth.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthorFollowRepository authorFollowRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthServiceImpl authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(1L);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPasswordHash("hashedPassword");
        user.setRole(Role.READER);
        user.setIsActive(true);
    }

    @Test
    void register_Success_ShouldSaveUser() {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername("testuser");
        request.setEmail("test@example.com");
        request.setPassword("password");

        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        User result = authService.register(request);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_ExistingUser_ShouldThrowException() {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername("testuser");

        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
    }

    @Test
    void login_Success_ShouldReturnUser() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setUsername("testuser");
        request.setPassword("password");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hashedPassword")).thenReturn(true);

        User result = authService.login(request);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
    }

    @Test
    void login_InvalidPassword_ShouldThrowException() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setUsername("testuser");
        request.setPassword("wrong");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashedPassword")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    }

    @Test
    void validateToken_Invalidated_ShouldThrowException() {
        authService.logout("token");
        assertThrows(IllegalArgumentException.class, () -> authService.validateToken("token"));
    }

    @Test
    void getUserById_Found_ShouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        User result = authService.getUserById(1L);
        assertEquals(1L, result.getUserId());
    }

    @Test
    void getUserById_NotFound_ShouldThrowException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> authService.getUserById(1L));
    }

    @Test
    void followAuthor_Success_ShouldSaveFollow() {
        user.setRole(Role.PRO);

        User author = new User();
        author.setUserId(2L);
        author.setRole(Role.AUTHOR);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.findById(2L)).thenReturn(Optional.of(author));
        when(authorFollowRepository.existsByFollowerIdAndAuthorId(1L, 2L)).thenReturn(false);

        authService.followAuthor(1L, 2L);

        verify(authorFollowRepository).save(any());
    }

    @Test
    void changeUserRole_Valid_ShouldUpdate() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        User result = authService.changeUserRole(1L, "AUTHOR");

        assertEquals(Role.AUTHOR, result.getRole());
    }

    @Test
    void changeUserRole_Pro_ShouldUpdate() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        User result = authService.changeUserRole(1L, "PRO");

        assertEquals(Role.PRO, result.getRole());
    }
}
