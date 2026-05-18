package com.inkwell.comment.controller;

import com.inkwell.comment.client.AuditClient;
import com.inkwell.comment.client.AuthClient;
import com.inkwell.comment.dto.AuditLogRequestDTO;
import com.inkwell.comment.dto.UserSummaryDTO;
import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.service.CommentService;
import com.inkwell.comment.dto.CommentRequestDTO;
import com.inkwell.comment.dto.CommentResponseDTO;
import com.inkwell.comment.dto.CommentSettingsDTO;
import com.inkwell.comment.dto.MessageResponseDTO;
import com.inkwell.comment.utils.JwtUtil;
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
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private static final Logger logger = LoggerFactory.getLogger(CommentController.class);

    private final CommentService commentService;
    private final JwtUtil jwtUtil;
    private final AuditClient auditClient;
    private final AuthClient authClient;

    @org.springframework.beans.factory.annotation.Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    private String getActorName(Long userId) {
        try {
            UserSummaryDTO user = authClient.getUserById(userId);
            return user != null ? user.getFullName() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private Long getUserIdFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractUserId(authHeader.substring(7));
    }

    private String getUserRoleFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractRole(authHeader.substring(7));
    }

    private boolean hasInternalAccess(String serviceToken) {
        return serviceToken != null && serviceToken.equals(internalServiceToken);
    }

    private boolean isAdmin(String authHeader) {
        return "ADMIN".equals(getUserRoleFromToken(authHeader));
    }

    // POST /api/comments - Add comment
    @PostMapping
    public ResponseEntity<?> addComment(@Valid @RequestBody CommentRequestDTO request,
                                         @RequestHeader(value = "Authorization", required = false) String authHeader) {
if (authHeader == null) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(new MessageResponseDTO("Authentication required", false));
}

Long authorId = getUserIdFromToken(authHeader);
if (authorId == null) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(new MessageResponseDTO("Invalid authentication token", false));
}
Comment comment = commentService.addComment(request, authorId);
CommentResponseDTO response = commentService.convertToResponseDTO(comment);

return ResponseEntity.status(HttpStatus.CREATED)
        .body(new MessageResponseDTO("Comment added successfully", true, response));

    }

    // GET /api/comments/post/{postId} - Get all comments for a post (threaded)
    @GetMapping("/post/{postId}")
    public ResponseEntity<?> getCommentsByPost(@PathVariable Long postId) {
List<Comment> topLevelComments = commentService.getTopLevelCommentsByPost(postId);
List<CommentResponseDTO> threadedComments = commentService.buildThreadedComments(topLevelComments);
return ResponseEntity.ok(threadedComments);

    }

    // GET /api/comments/{id} - Get comment by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getCommentById(@PathVariable Long id) {
Comment comment = commentService.getCommentById(id);
CommentResponseDTO response = commentService.convertToResponseDTO(comment);
return ResponseEntity.ok(response);

    }

    // GET /api/comments/{id}/replies - Get replies for a comment
    @GetMapping("/{id}/replies")
    public ResponseEntity<?> getReplies(@PathVariable Long id) {
List<Comment> replies = commentService.getReplies(id);
List<CommentResponseDTO> responses = replies.stream()
        .map(commentService::convertToResponseDTO)
        .collect(Collectors.toList());
return ResponseEntity.ok(responses);

    }

    // PUT /api/comments/{id} - Update comment
    @PutMapping("/{id}")
    public ResponseEntity<?> updateComment(@PathVariable Long id,
                                            @RequestBody Map<String, String> request,
                                            @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
String content = request.get("content");
Comment comment = commentService.updateComment(id, content, userId);
CommentResponseDTO response = commentService.convertToResponseDTO(comment);
return ResponseEntity.ok(new MessageResponseDTO("Comment updated successfully", true, response));

    }

    // DELETE /api/comments/{id} - Delete comment (soft delete)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteComment(@PathVariable Long id,
                                            @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
commentService.deleteComment(id, userId);
return ResponseEntity.ok(new MessageResponseDTO("Comment deleted successfully", true));

    }

    // DELETE /api/comments/{id}/moderate - Delete comment as admin or post author
    @DeleteMapping("/{id}/moderate")
    public ResponseEntity<?> moderateDeleteComment(@PathVariable Long id,
                                                   @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
String role = getUserRoleFromToken(authHeader);
commentService.moderateDeleteComment(id, userId, role);

auditClient.createAuditLog(new AuditLogRequestDTO(
    userId, getActorName(userId), role, "COMMENT_MODERATE_DELETE", "COMMENT",
    String.valueOf(id), "Moderated (deleted) comment", "comment-service"
));

return ResponseEntity.ok(new MessageResponseDTO("Comment moderated successfully", true));

    }

    // PUT /api/comments/{id}/approve - Approve comment (Admin only)
    @PutMapping("/{id}/approve")
    public ResponseEntity<?> approveComment(@PathVariable Long id,
                                             @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
String role = getUserRoleFromToken(authHeader);
commentService.approveComment(id, userId, role);

auditClient.createAuditLog(new AuditLogRequestDTO(
    userId, getActorName(userId), role, "COMMENT_APPROVE", "COMMENT",
    String.valueOf(id), "Approved comment", "comment-service"
));

return ResponseEntity.ok(new MessageResponseDTO("Comment approved successfully", true));

    }

    // PUT /api/comments/{id}/reject - Reject comment (Admin only)
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> rejectComment(@PathVariable Long id,
                                            @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
String role = getUserRoleFromToken(authHeader);
commentService.rejectComment(id, userId, role);

auditClient.createAuditLog(new AuditLogRequestDTO(
    userId, getActorName(userId), role, "COMMENT_REJECT", "COMMENT",
    String.valueOf(id), "Rejected comment", "comment-service"
));

return ResponseEntity.ok(new MessageResponseDTO("Comment rejected successfully", true));

    }

    // PUT /api/comments/{id}/like - Like a comment
    @PutMapping("/{id}/like")
    public ResponseEntity<?> likeComment(@PathVariable Long id,
                                          @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
commentService.likeComment(id, userId);

Map<String, Object> response = new HashMap<>();
response.put("message", "Comment liked successfully");
response.put("success", true);
response.put("likesCount", commentService.getCommentLikeCount(id));

return ResponseEntity.ok(response);

    }

    // PUT /api/comments/{id}/unlike - Unlike a comment
    @PutMapping("/{id}/unlike")
    public ResponseEntity<?> unlikeComment(@PathVariable Long id,
                                            @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
commentService.unlikeComment(id, userId);

Map<String, Object> response = new HashMap<>();
response.put("message", "Comment unliked successfully");
response.put("success", true);
response.put("likesCount", commentService.getCommentLikeCount(id));

return ResponseEntity.ok(response);

    }

    // Check if user has liked a comment
    @GetMapping("/{id}/has-liked")
    public ResponseEntity<?> hasUserLikedComment(@PathVariable Long id,
                                                  @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
boolean hasLiked = commentService.hasUserLikedComment(id, userId);
long likeCount = commentService.getCommentLikeCount(id);

Map<String, Object> response = new HashMap<>();
response.put("hasLiked", hasLiked);
response.put("likesCount", likeCount);

return ResponseEntity.ok(response);

    }

    // Get comment like count only
    @GetMapping("/{id}/likes-count")
    public ResponseEntity<?> getCommentLikeCount(@PathVariable Long id) {
long likeCount = commentService.getCommentLikeCount(id);

Map<String, Object> response = new HashMap<>();
response.put("commentId", id);
response.put("likesCount", likeCount);

return ResponseEntity.ok(response);

    }

    // Check if user can moderate a comment
    @GetMapping("/{id}/can-moderate")
    public ResponseEntity<?> canModerateComment(@PathVariable Long id,
                                                 @RequestHeader("Authorization") String authHeader) {
Long userId = getUserIdFromToken(authHeader);
String role = getUserRoleFromToken(authHeader);
boolean canModerate = commentService.canModerateComment(id, userId, role);

Map<String, Object> response = new HashMap<>();
response.put("canModerate", canModerate);

return ResponseEntity.ok(response);

    }

    // GET /api/comments/count/post/{postId} - Get comment count for a post
    @GetMapping("/count/post/{postId}")
    public ResponseEntity<?> getCommentCount(@PathVariable Long postId) {
Long count = commentService.getCommentCount(postId);
Map<String, Object> response = new HashMap<>();
response.put("postId", postId);
response.put("commentCount", count);
return ResponseEntity.ok(response);

    }

    @GetMapping("/settings")
    public ResponseEntity<?> getSettings(@RequestHeader("Authorization") String authHeader) {
        String role = getUserRoleFromToken(authHeader);
        if (!"ADMIN".equals(role) && !"AUTHOR".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins and authors can view comment settings", false));
        }
        return ResponseEntity.ok(commentService.getSettings());
    }

    @PutMapping("/settings")
    public ResponseEntity<?> updateSettings(@RequestBody CommentSettingsDTO request,
                                             @RequestHeader("Authorization") String authHeader) {
        String role = getUserRoleFromToken(authHeader);
        if (!"ADMIN".equals(role) && !"AUTHOR".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins and authors can update comment settings", false));
        }
        com.inkwell.comment.entity.CommentSettings settings = commentService.updateSettings(request);
        return ResponseEntity.ok(new MessageResponseDTO("Comment settings updated successfully", true, settings));
    }

    // DELETE /api/comments/post/{postId} - Internal cleanup when a post is deleted
    @DeleteMapping("/post/{postId}")
    public ResponseEntity<?> deleteCommentsByPost(@PathVariable Long postId,
                                                  @RequestHeader(value = "X-Service-Token", required = false) String serviceToken) {
        if (!hasInternalAccess(serviceToken)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only internal services can delete comments by post", false));
        }
        commentService.deleteCommentsByPost(postId);
        return ResponseEntity.ok(new MessageResponseDTO("Post comments deleted successfully", true));
    }
    // GET /api/comments/moderation-queue - Get pending comments (Admin or Author)
    @GetMapping("/moderation-queue")
    public ResponseEntity<?> getModerationQueue(@RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        String role = getUserRoleFromToken(authHeader);
        
        List<Comment> pending;
        if ("ADMIN".equals(role)) {
            pending = commentService.getPendingComments();
        } else {
            pending = commentService.getPendingCommentsForAuthor(userId);
        }
        
        List<CommentResponseDTO> responses = pending.stream()
                .map(commentService::convertToResponseDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // GET /api/comments/count/bulk - Get total comment count for a list of post IDs
    @GetMapping("/count/bulk")
    public ResponseEntity<?> getTotalCommentsForPosts(@RequestParam List<Long> postIds) {
        Long total = commentService.getTotalCommentsForPosts(postIds);
        Map<String, Object> response = new HashMap<>();
        response.put("totalComments", total);
        return ResponseEntity.ok(response);
    }
}
