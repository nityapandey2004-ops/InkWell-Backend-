package com.inkwell.comment.repository;

import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.entity.CommentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Find by commentId (explicit method as per spec)
    Optional<Comment> findByCommentId(Long commentId);

    // Find comments by post ID
    List<Comment> findByPostId(Long postId);

    // Find comments by author ID
    List<Comment> findByAuthorId(Long authorId);

    // Find top-level comments (parentCommentId is null)
    @Query("SELECT c FROM Comment c WHERE c.postId = :postId AND c.parentCommentId IS NULL")
    List<Comment> findTopLevelByPostId(@Param("postId") Long postId);

    // Find replies for a specific comment
    List<Comment> findByParentCommentId(Long parentCommentId);

    // Find comments by status
    List<Comment> findByStatus(CommentStatus status);

    // Count comments by post
    Long countByPostId(Long postId);

    // Count approved comments by post
    Long countByPostIdAndStatus(Long postId, CommentStatus status);

    // Hard delete by commentId (as per spec)
    @Modifying
    @Transactional
    void deleteByCommentId(Long commentId);

    // Soft delete by updating status
    @Modifying
    @Transactional
    @Query("UPDATE Comment c SET c.status = 'DELETED', c.content = '[deleted]' WHERE c.commentId = :commentId")
    void softDeleteByCommentId(@Param("commentId") Long commentId);

    // Increment likes count
    @Modifying
    @Transactional
    @Query("UPDATE Comment c SET c.likesCount = c.likesCount + 1 WHERE c.commentId = :commentId")
    void incrementLikesCount(@Param("commentId") Long commentId);

    // Decrement likes count
    @Modifying
    @Transactional
    @Query("UPDATE Comment c SET c.likesCount = c.likesCount - 1 WHERE c.commentId = :commentId")
    void decrementLikesCount(@Param("commentId") Long commentId);

    // Find all approved comments for a post
    @Query("SELECT c FROM Comment c WHERE c.postId = :postId AND c.status = 'APPROVED' ORDER BY c.createdAt ASC")
    List<Comment> findApprovedByPostId(@Param("postId") Long postId);

    @Query("SELECT COUNT(c) FROM Comment c WHERE c.postId IN :postIds AND c.status != 'DELETED'")
    Long countByPostIdIn(@Param("postIds") List<Long> postIds);
}
