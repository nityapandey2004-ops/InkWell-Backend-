package com.inkwell.comment.service;

import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.entity.CommentSettings;
import com.inkwell.comment.dto.CommentRequestDTO;
import com.inkwell.comment.dto.CommentResponseDTO;
import com.inkwell.comment.dto.CommentSettingsDTO;
import java.util.List;

public interface CommentService {

    // CRUD Operations
    Comment addComment(CommentRequestDTO request, Long authorId);
    Comment updateComment(Long commentId, String content, Long userId);
    void deleteComment(Long commentId, Long userId);
    void deleteCommentsByPost(Long postId);
    void moderateDeleteComment(Long commentId, Long userId, String userRole);

    // Get Operations
    Comment getCommentById(Long commentId);
    List<Comment> getCommentsByPost(Long postId);
    List<Comment> getTopLevelCommentsByPost(Long postId);
    List<Comment> getReplies(Long parentCommentId);

    // Moderation Operations (Now supports both Admin AND Post Author)
    void approveComment(Long commentId, Long userId, String userRole);
    void rejectComment(Long commentId, Long userId, String userRole);
    boolean canModerateComment(Long commentId, Long userId, String userRole);

    // Like Operations (With duplicate prevention)
    void likeComment(Long commentId, Long userId);
    void unlikeComment(Long commentId, Long userId);
    boolean hasUserLikedComment(Long commentId, Long userId);
    long getCommentLikeCount(Long commentId);

    // Count Operations
    Long getCommentCount(Long postId);
    Long getTotalCommentsForPosts(List<Long> postIds);
    CommentSettings getSettings();
    CommentSettings updateSettings(CommentSettingsDTO request);

    // Helper Methods
    CommentResponseDTO convertToResponseDTO(Comment comment);
    List<CommentResponseDTO> buildThreadedComments(List<Comment> topLevelComments);

    List<Comment> getPendingComments();
    List<Comment> getPendingCommentsForAuthor(Long authorId);
}
