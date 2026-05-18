package com.inkwell.auth.repository;

import com.inkwell.auth.entity.AuthorFollow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuthorFollowRepository extends JpaRepository<AuthorFollow, Long> {
    boolean existsByFollowerIdAndAuthorId(Long followerId, Long authorId);
    void deleteByFollowerIdAndAuthorId(Long followerId, Long authorId);
    List<AuthorFollow> findByFollowerIdOrderByCreatedAtDesc(Long followerId);
    List<AuthorFollow> findByAuthorIdOrderByCreatedAtDesc(Long authorId);
}
