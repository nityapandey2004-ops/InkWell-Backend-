package com.inkwell.comment.repository;

import com.inkwell.comment.entity.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

    // Check if user has liked a specific comment
    boolean existsByCommentIdAndUserId(Long commentId, Long userId);

    // Delete like by comment and user
    @Modifying
    @Transactional
    void deleteByCommentIdAndUserId(Long commentId, Long userId);

    // Count likes for a comment
    long countByCommentId(Long commentId);
}
