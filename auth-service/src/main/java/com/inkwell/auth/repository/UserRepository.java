package com.inkwell.auth.repository;

import com.inkwell.auth.entity.User;
import com.inkwell.auth.entity.User.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    
    // Basic find methods
    Optional<User> findByUsername(String username);
    
    Optional<User> findByEmail(String email);
    
    Optional<User> findByUserId(Long userId);
    
    // Exists methods
    boolean existsByUsername(String username);
    
    boolean existsByEmail(String email);
    
    // Find by role
    List<User> findAllByRole(Role role);
    
    // Search by username (partial match)
    @Query("SELECT u FROM User u WHERE u.username LIKE %:keyword%")
    List<User> searchByUsername(@Param("keyword") String keyword);
    
    // Delete by user id
    @Modifying
    @Transactional
    @Query("DELETE FROM User u WHERE u.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);
    
    // Find active users
    List<User> findByIsActiveTrue();
    
    // Find inactive users
    List<User> findByIsActiveFalse();
}
