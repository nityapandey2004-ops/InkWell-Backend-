package com.inkwell.comment.serviceImpl;

import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.entity.CommentStatus;
import com.inkwell.comment.entity.CommentLike;
import com.inkwell.comment.entity.CommentSettings;
import com.inkwell.comment.client.AuthClient;
import com.inkwell.comment.repository.CommentRepository;
import com.inkwell.comment.repository.CommentLikeRepository;
import com.inkwell.comment.repository.CommentSettingsRepository;
import com.inkwell.comment.service.CommentService;
import com.inkwell.comment.dto.CommentRequestDTO;
import com.inkwell.comment.dto.CommentResponseDTO;
import com.inkwell.comment.dto.CommentSettingsDTO;
import com.inkwell.comment.dto.NotificationRequestDTO;
import com.inkwell.comment.dto.UserSummaryDTO;
import com.inkwell.comment.client.PostClient;
import com.inkwell.comment.exception.ResourceNotFoundException;
import com.inkwell.comment.mapper.CommentMapper;
import com.inkwell.comment.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private static final Logger logger = LoggerFactory.getLogger(CommentServiceImpl.class);

    private final CommentRepository commentRepository;

    private final CommentLikeRepository commentLikeRepository;

    private final CommentSettingsRepository commentSettingsRepository;

    private final PostClient postClient;

    private final AuthClient authClient;

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    private static final Pattern MENTION_PATTERN = Pattern.compile("@([A-Za-z0-9_\\.\\-]+)");
    private static final Pattern CHARACTER_REFERENCE_PATTERN = Pattern.compile("&#(x[0-9A-Fa-f]+|\\d+);");

    // OWASP HTML Sanitizer Policy for comments (stricter than posts)
    // Allows only basic formatting (b, i, em, strong) and links. No images or complex blocks.
    private static final PolicyFactory POLICY = Sanitizers.FORMATTING.and(Sanitizers.LINKS);

    @Override
    public Comment addComment(CommentRequestDTO request, Long authorId) {
        logger.info("Adding comment to post: {} by user: {}", request.getPostId(), authorId);

        // Verify post exists (Feign call to Post Service)
        try {
            boolean postExists = postClient.postExists(request.getPostId());
            if (!postExists) {
                throw new ResourceNotFoundException("Post not found with ID: " + request.getPostId());
            }
        } catch (Exception e) {
            logger.error("Failed to verify post: {}", e.getMessage());
            throw new ResourceNotFoundException("Post not found or Post Service unavailable");
        }

        // Check if replying to an existing comment (two-level threading only)
        if (request.getParentCommentId() != null) {
            Comment parentComment = getCommentById(request.getParentCommentId());
            if (parentComment.getParentCommentId() != null) {
                throw new RuntimeException("Replies can only be added to top-level comments (no nested replies)");
            }
        }

        Comment comment = new Comment();
        comment.setPostId(request.getPostId());
        comment.setAuthorId(authorId);
        comment.setParentCommentId(request.getParentCommentId());
        
        // Sanitize comment content
        String sanitizedContent = sanitizeCommentContent(request.getContent());
        comment.setContent(sanitizedContent);
        
        comment.setStatus(isModerationRequired() ? CommentStatus.PENDING : CommentStatus.APPROVED);
        comment.setLikesCount(0);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());

        Comment savedComment = commentRepository.save(comment);
        dispatchNotifications(savedComment);
        logger.info("Comment added successfully with ID: {}", savedComment.getCommentId());
        return savedComment;
    }

    @Override
    public Comment updateComment(Long commentId, String content, Long userId) {
        logger.info("Updating comment: {} by user: {}", commentId, userId);

        Comment comment = getCommentById(commentId);

        // Check if user is the author
        if (!comment.getAuthorId().equals(userId)) {
            throw new RuntimeException("You can only edit your own comments");
        }

        if (!isWithinEditWindow(comment)) {
            throw new RuntimeException("The comment edit window has expired");
        }

        // Check if comment is already deleted
        if (comment.getStatus() == CommentStatus.DELETED) {
            throw new RuntimeException("Cannot edit a deleted comment");
        }

        String sanitizedContent = sanitizeCommentContent(content);
        comment.setContent(sanitizedContent);
        comment.setUpdatedAt(LocalDateTime.now());

        Comment updatedComment = commentRepository.save(comment);
        logger.info("Comment updated successfully: {}", commentId);
        return updatedComment;
    }

    @Override
    public void deleteComment(Long commentId, Long userId) {
        logger.info("Deleting comment: {} by user: {}", commentId, userId);

        Comment comment = getCommentById(commentId);

        // Check if user is the author
        if (!comment.getAuthorId().equals(userId)) {
            throw new RuntimeException("You can only delete your own comments");
        }

        if (!isWithinEditWindow(comment)) {
            throw new RuntimeException("The comment delete window has expired");
        }

        // Soft delete the comment
        commentRepository.softDeleteByCommentId(commentId);

        // ALSO SOFT DELETE ALL REPLIES (Cascade delete)
        List<Comment> replies = commentRepository.findByParentCommentId(commentId);
        for (Comment reply : replies) {
            commentRepository.softDeleteByCommentId(reply.getCommentId());
            logger.info("Reply soft deleted: {}", reply.getCommentId());
        }

        logger.info("Comment and its {} replies soft deleted: {}", replies.size(), commentId);
    }

    @Override
    public void moderateDeleteComment(Long commentId, Long userId, String userRole) {
        if (!canModerateComment(commentId, userId, userRole)) {
            throw new RuntimeException("Only admins or post authors can delete this comment");
        }
        commentRepository.softDeleteByCommentId(commentId);
        List<Comment> replies = commentRepository.findByParentCommentId(commentId);
        for (Comment reply : replies) {
            commentRepository.softDeleteByCommentId(reply.getCommentId());
        }
    }

    @Override
    public void deleteCommentsByPost(Long postId) {
        List<Comment> comments = commentRepository.findByPostId(postId);
        for (Comment comment : comments) {
            commentRepository.softDeleteByCommentId(comment.getCommentId());
        }
        logger.info("Soft deleted {} comments for post {}", comments.size(), postId);
    }

    @Override
    public Comment getCommentById(Long commentId) {
        logger.debug("Fetching comment by ID: {}", commentId);
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found with ID: " + commentId));
    }

    @Override
    public List<Comment> getCommentsByPost(Long postId) {
        logger.debug("Fetching all comments for post: {}", postId);
        return commentRepository.findByPostId(postId);
    }

    @Override
    public List<Comment> getTopLevelCommentsByPost(Long postId) {
        logger.debug("Fetching top-level comments for post: {}", postId);
        return commentRepository.findTopLevelByPostId(postId);
    }

    @Override
    public List<Comment> getReplies(Long parentCommentId) {
        logger.debug("Fetching replies for comment: {}", parentCommentId);
        return commentRepository.findByParentCommentId(parentCommentId);
    }

    // ==================== MODERATION OPERATIONS (Admin OR Post Author) ====================

    @Override
    public boolean canModerateComment(Long commentId, Long userId, String userRole) {
        // Admin can moderate everything
        if ("ADMIN".equals(userRole)) {
            return true;
        }

        // Check if user is the author of the post
        Comment comment = getCommentById(commentId);
        try {
            Number postAuthorId = postClient.getPostAuthorId(comment.getPostId());
            return postAuthorId != null && postAuthorId.longValue() == userId.longValue();
        } catch (Exception e) {
            logger.error("Failed to get post author: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void approveComment(Long commentId, Long userId, String userRole) {
        logger.info("Approving comment: {} by user: {} with role: {}", commentId, userId, userRole);

        Comment comment = getCommentById(commentId);

        // Check if user can moderate (Admin OR Post Author)
        if (!canModerateComment(commentId, userId, userRole)) {
            throw new RuntimeException("Only admins or post authors can approve comments");
        }

        // Cannot approve already approved comments
        if (comment.getStatus() == CommentStatus.APPROVED) {
            throw new RuntimeException("Comment is already approved");
        }

        comment.setStatus(CommentStatus.APPROVED);
        comment.setUpdatedAt(LocalDateTime.now());
        commentRepository.save(comment);
        logger.info("Comment approved: {}", commentId);
    }

    @Override
    public void rejectComment(Long commentId, Long userId, String userRole) {
        logger.info("Rejecting comment: {} by user: {} with role: {}", commentId, userId, userRole);

        Comment comment = getCommentById(commentId);

        // Check if user can moderate (Admin OR Post Author)
        if (!canModerateComment(commentId, userId, userRole)) {
            throw new RuntimeException("Only admins or post authors can reject comments");
        }

        comment.setStatus(CommentStatus.REJECTED);
        comment.setUpdatedAt(LocalDateTime.now());
        commentRepository.save(comment);
        logger.info("Comment rejected: {}", commentId);
    }

    @Override
    public void likeComment(Long commentId, Long userId) {
        logger.info("User: {} trying to like comment: {}", userId, commentId);

        // Check if comment exists
        Comment comment = getCommentById(commentId);

        // Check if user already liked this comment
        if (commentLikeRepository.existsByCommentIdAndUserId(commentId, userId)) {
            logger.warn("User: {} already liked comment: {}", userId, commentId);
            throw new RuntimeException("You have already liked this comment");
        }

        // Create new like record
        CommentLike commentLike = new CommentLike();
        commentLike.setCommentId(commentId);
        commentLike.setUserId(userId);
        commentLikeRepository.save(commentLike);

        // Increment likes count
        commentRepository.incrementLikesCount(commentId);

        logger.info("User: {} liked comment: {} successfully", userId, commentId);
    }

    @Override
    public void unlikeComment(Long commentId, Long userId) {
        logger.info("User: {} trying to unlike comment: {}", userId, commentId);

        // Check if comment exists
        Comment comment = getCommentById(commentId);

        // Check if user has liked this comment
        if (!commentLikeRepository.existsByCommentIdAndUserId(commentId, userId)) {
            logger.warn("User: {} has not liked comment: {}", userId, commentId);
            throw new RuntimeException("You have not liked this comment");
        }

        // Delete the like record
        commentLikeRepository.deleteByCommentIdAndUserId(commentId, userId);

        // Decrement likes count
        commentRepository.decrementLikesCount(commentId);

        logger.info("User: {} unliked comment: {} successfully", userId, commentId);
    }

    @Override
    public boolean hasUserLikedComment(Long commentId, Long userId) {
        return commentLikeRepository.existsByCommentIdAndUserId(commentId, userId);
    }

    @Override
    public long getCommentLikeCount(Long commentId) {
        return commentLikeRepository.countByCommentId(commentId);
    }

    @Override
    public Long getCommentCount(Long postId) {
        logger.debug("Counting comments for post: {}", postId);
        return commentRepository.countByPostId(postId);
    }

    @Override
    public Long getTotalCommentsForPosts(List<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return 0L;
        }
        return commentRepository.countByPostIdIn(postIds);
    }

    @Override
    public CommentSettings getSettings() {
        return getOrCreateSettings();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public CommentSettings updateSettings(CommentSettingsDTO request) {
        CommentSettings settings = getOrCreateSettings();
        if (request.getModerationRequired() != null) {
            settings.setModerationRequired(request.getModerationRequired());
        }
        if (request.getEditWindowMinutes() != null) {
            settings.setEditWindowMinutes(request.getEditWindowMinutes());
        }
        return commentSettingsRepository.save(settings);
    }

    @Override
    public CommentResponseDTO convertToResponseDTO(Comment comment) {
        CommentResponseDTO dto = CommentMapper.toResponseDTO(comment);
        enrichAuthor(dto, comment.getAuthorId());
        return dto;
    }

    @Override
    public List<CommentResponseDTO> buildThreadedComments(List<Comment> topLevelComments) {
        // Build a map of commentId -> DTO (exclude deleted comments)
        Map<Long, CommentResponseDTO> commentMap = topLevelComments.stream()
                .filter(comment -> comment.getStatus() != CommentStatus.DELETED)
                .map(this::convertToResponseDTO)
                .collect(Collectors.toMap(CommentResponseDTO::getCommentId, dto -> dto));

        // Fetch replies and add to parent comments
        for (CommentResponseDTO parentDTO : commentMap.values()) {
            List<Comment> replies = getReplies(parentDTO.getCommentId());
            List<CommentResponseDTO> replyDTOs = replies.stream()
                    .filter(reply -> reply.getStatus() == CommentStatus.APPROVED)
                    .map(this::convertToResponseDTO)
                    .collect(Collectors.toList());
            parentDTO.setReplies(replyDTOs);
        }

        return commentMap.values().stream()
                .filter(dto -> dto.getStatus() == CommentStatus.APPROVED)
                .collect(Collectors.toList());
    }

    private void enrichAuthor(CommentResponseDTO dto, Long authorId) {
        try {
            UserSummaryDTO author = authClient.getUserById(authorId);
            if (author != null) {
                dto.setAuthorUsername(author.getUsername());
                dto.setAuthorName(author.getFullName());
                dto.setAuthorAvatar(author.getAvatarUrl());
                return;
            }
        } catch (Exception exception) {
            logger.warn("Unable to enrich comment author {}: {}", authorId, exception.getMessage());
        }

        dto.setAuthorUsername("user" + authorId);
        dto.setAuthorName("User " + authorId);
        dto.setAuthorAvatar(null);
    }

    private void dispatchNotifications(Comment comment) {
        Set<Long> notifiedUserIds = new HashSet<>();
        UserSummaryDTO actor = safeGetUserById(comment.getAuthorId());
        String actorName = actor != null && actor.getFullName() != null && !actor.getFullName().isBlank()
                ? actor.getFullName()
                : "A reader";

        try {
            Long postAuthorId = postClient.getPostAuthorId(comment.getPostId());
            if (postAuthorId != null && !postAuthorId.equals(comment.getAuthorId())) {
                UserSummaryDTO postAuthor = safeGetUserById(postAuthorId);
                sendNotification(
                        postAuthorId,
                        notifiedUserIds,
                        comment.getAuthorId(),
                        "NEW_COMMENT",
                        "New comment on your post",
                        actorName + " commented on your post.",
                        comment.getCommentId(),
                        "COMMENT",
                        postAuthor != null ? postAuthor.getEmail() : null,
                        "New comment on your InkWell post",
                        actorName + " commented on one of your posts."
                );
            }
        } catch (Exception exception) {
            logger.warn("Unable to notify post author for comment {}: {}", comment.getCommentId(), exception.getMessage());
        }

        if (comment.getParentCommentId() != null) {
            try {
                Comment parentComment = getCommentById(comment.getParentCommentId());
                if (!parentComment.getAuthorId().equals(comment.getAuthorId())) {
                    UserSummaryDTO parentAuthor = safeGetUserById(parentComment.getAuthorId());
                    sendNotification(
                            parentComment.getAuthorId(),
                            notifiedUserIds,
                            comment.getAuthorId(),
                            "COMMENT_REPLY",
                            "New reply to your comment",
                            actorName + " replied to your comment.",
                            comment.getCommentId(),
                            "COMMENT",
                            parentAuthor != null ? parentAuthor.getEmail() : null,
                            "New reply on InkWell",
                            actorName + " replied to your comment."
                    );
                }
            } catch (Exception exception) {
                logger.warn("Unable to notify parent commenter for comment {}: {}", comment.getCommentId(), exception.getMessage());
            }
        }

        notifyMentionedUsers(comment, actorName, notifiedUserIds);
    }

    private void notifyMentionedUsers(Comment comment, String actorName, Set<Long> notifiedUserIds) {
        Matcher matcher = MENTION_PATTERN.matcher(comment.getContent());
        while (matcher.find()) {
            String username = matcher.group(1);
            try {
                UserSummaryDTO mentionedUser = authClient.getUserByUsername(username);
                if (mentionedUser == null || mentionedUser.getUserId() == null || mentionedUser.getUserId().equals(comment.getAuthorId())) {
                    continue;
                }
                sendNotification(
                        mentionedUser.getUserId(),
                        notifiedUserIds,
                        comment.getAuthorId(),
                        "MENTION",
                        "You were mentioned in a comment",
                        actorName + " mentioned you in a comment.",
                        comment.getCommentId(),
                        "COMMENT",
                        mentionedUser.getEmail(),
                        "You were mentioned on InkWell",
                        actorName + " mentioned you in a comment."
                );
            } catch (Exception exception) {
                logger.debug("Skipping unresolved mention @{}: {}", username, exception.getMessage());
            }
        }
    }

    private String sanitizeCommentContent(String content) {
        return decodeSafeCharacterReferences(POLICY.sanitize(content));
    }

    private String decodeSafeCharacterReferences(String content) {
        Matcher matcher = CHARACTER_REFERENCE_PATTERN.matcher(content);
        StringBuffer decoded = new StringBuffer();

        while (matcher.find()) {
            int codePoint = parseCharacterReference(matcher.group(1));
            if (codePoint == '@' || codePoint >= 128) {
                matcher.appendReplacement(decoded, Matcher.quoteReplacement(new String(Character.toChars(codePoint))));
            } else {
                matcher.appendReplacement(decoded, Matcher.quoteReplacement(matcher.group(0)));
            }
        }

        matcher.appendTail(decoded);
        return decoded.toString();
    }

    private int parseCharacterReference(String reference) {
        try {
            int codePoint = reference.regionMatches(true, 0, "x", 0, 1)
                    ? Integer.parseInt(reference.substring(1), 16)
                    : Integer.parseInt(reference);
            return Character.isValidCodePoint(codePoint) ? codePoint : -1;
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private UserSummaryDTO safeGetUserById(Long userId) {
        try {
            return authClient.getUserById(userId);
        } catch (Exception exception) {
            logger.warn("Unable to fetch user {}: {}", userId, exception.getMessage());
            return null;
        }
    }

    private void sendNotification(Long recipientId,
                                  Set<Long> notifiedUserIds,
                                  Long actorId,
                                  String type,
                                  String title,
                                  String message,
                                  Long relatedId,
                                  String relatedType,
                                  String emailTo,
                                  String emailSubject,
                                  String emailMessage) {
        if (recipientId == null || notifiedUserIds.contains(recipientId)) {
            return;
        }

        NotificationRequestDTO request = new NotificationRequestDTO();
        request.setRecipientId(recipientId);
        request.setActorId(actorId);
        request.setType(type);
        request.setTitle(title);
        request.setMessage(message);
        request.setRelatedId(relatedId);
        request.setRelatedType(relatedType);
        request.setEmailTo(emailTo);
        request.setEmailSubject(emailSubject);
        request.setEmailMessage(emailMessage);

        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.COMMENT_EXCHANGE, "comment.notification", request);
            notifiedUserIds.add(recipientId);
        } catch (Exception exception) {
            logger.warn("Unable to queue notification to {}: {}", recipientId, exception.getMessage());
        }
    }

    private boolean isModerationRequired() {
        return Boolean.TRUE.equals(getOrCreateSettings().getModerationRequired());
    }

    private boolean isWithinEditWindow(Comment comment) {
        int windowMinutes = getOrCreateSettings().getEditWindowMinutes();
        return comment.getCreatedAt() != null
                && comment.getCreatedAt().plusMinutes(windowMinutes).isAfter(LocalDateTime.now());
    }

    private CommentSettings getOrCreateSettings() {
        return commentSettingsRepository.findById(1L).orElseGet(() -> {
            CommentSettings settings = new CommentSettings();
            settings.setSettingsId(1L);
            settings.setModerationRequired(false);
            settings.setEditWindowMinutes(15);
            return commentSettingsRepository.save(settings);
        });
    }
    @Override
    public List<Comment> getPendingComments() {
        return commentRepository.findByStatus(CommentStatus.PENDING);
    }

    @Override
    public List<Comment> getPendingCommentsForAuthor(Long authorId) {
        List<Comment> allPending = commentRepository.findByStatus(CommentStatus.PENDING);
        return allPending.stream()
            .filter(c -> {
                try {
                    Number postAuthorId = postClient.getPostAuthorId(c.getPostId());
                    return postAuthorId != null && postAuthorId.longValue() == authorId.longValue();
                } catch (Exception e) {
                    logger.error("Error fetching author for post {}: {}", c.getPostId(), e.getMessage());
                    return false;
                }
            })
            .collect(Collectors.toList());
    }
}
