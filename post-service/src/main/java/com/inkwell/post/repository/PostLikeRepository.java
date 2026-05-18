package com.inkwell.post.repository;

import com.inkwell.post.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    // Check if user has liked a specific post
    Optional<PostLike> findByPostIdAndUserId(Long postId, Long userId);

    // Check if like exists
    boolean existsByPostIdAndUserId(Long postId, Long userId);

    // Delete like by post and user
    @Modifying
    @Transactional
    void deleteByPostIdAndUserId(Long postId, Long userId);

    // Count likes for a post
    long countByPostId(Long postId);
}
