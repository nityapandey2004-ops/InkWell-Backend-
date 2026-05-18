package com.inkwell.comment.dto;

import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.entity.CommentStatus;
import com.inkwell.comment.exception.GlobalExceptionHandler;
import com.inkwell.comment.exception.ResourceNotFoundException;
import com.inkwell.comment.mapper.CommentMapper;
import com.inkwell.comment.utils.CommentValidator;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommentDtoUtilityTest {

    @Test
    void commentDtos_ShouldExposeAllFields() {
        LocalDateTime now = LocalDateTime.now();
        CommentResponseDTO response = new CommentResponseDTO(1L, 2L, 3L, 4L, "body", 5, CommentStatus.APPROVED, now, now);
        response.setAuthorUsername("author");
        response.setAuthorName("Author Name");
        response.setAuthorAvatar("/avatar.png");
        response.setUserHasLiked(true);
        response.setReplies(List.of(new CommentResponseDTO()));

        CommentRequestDTO request = new CommentRequestDTO();
        request.setPostId(2L);
        request.setParentCommentId(4L);
        request.setContent("body");

        CommentSettingsDTO settings = new CommentSettingsDTO();
        settings.setModerationRequired(true);
        settings.setEditWindowMinutes(15);

        assertAll(
                () -> assertEquals(1L, response.getCommentId()),
                () -> assertEquals(2L, response.getPostId()),
                () -> assertEquals(3L, response.getAuthorId()),
                () -> assertEquals("author", response.getAuthorUsername()),
                () -> assertEquals("Author Name", response.getAuthorName()),
                () -> assertEquals("/avatar.png", response.getAuthorAvatar()),
                () -> assertEquals(4L, response.getParentCommentId()),
                () -> assertEquals("body", response.getContent()),
                () -> assertEquals(5, response.getLikesCount()),
                () -> assertTrue(response.getUserHasLiked()),
                () -> assertEquals(CommentStatus.APPROVED, response.getStatus()),
                () -> assertEquals(now, response.getCreatedAt()),
                () -> assertEquals(now, response.getUpdatedAt()),
                () -> assertEquals(1, response.getReplies().size()),
                () -> assertEquals(2L, request.getPostId()),
                () -> assertEquals(4L, request.getParentCommentId()),
                () -> assertEquals("body", request.getContent()),
                () -> assertTrue(settings.getModerationRequired()),
                () -> assertEquals(15, settings.getEditWindowMinutes())
        );
    }

    @Test
    void integrationDtos_ShouldExposeAllFields() {
        AuditLogRequestDTO audit = new AuditLogRequestDTO(1L, "actor", "ADMIN", "CREATE", "COMMENT", "1", "details", "comment-service");
        audit.setDetails("updated");

        NotificationRequestDTO notification = new NotificationRequestDTO();
        notification.setRecipientId(2L);
        notification.setActorId(1L);
        notification.setType("COMMENT_REPLY");
        notification.setTitle("title");
        notification.setMessage("message");
        notification.setRelatedId(9L);
        notification.setRelatedType("COMMENT");
        notification.setEmailTo("reader@example.com");
        notification.setEmailSubject("subject");
        notification.setEmailMessage("email");

        UserSummaryDTO user = new UserSummaryDTO();
        user.setUserId(3L);
        user.setUsername("reader");
        user.setEmail("reader@example.com");
        user.setFullName("Reader User");
        user.setAvatarUrl("/reader.png");
        user.setRole("READER");

        MessageResponseDTO message = new MessageResponseDTO("ok", true, user);
        message.setMessage("done");
        message.setSuccess(false);
        message.setData(notification);

        assertAll(
                () -> assertEquals(1L, audit.getActorId()),
                () -> assertEquals("actor", audit.getActorName()),
                () -> assertEquals("ADMIN", audit.getActorRole()),
                () -> assertEquals("CREATE", audit.getAction()),
                () -> assertEquals("COMMENT", audit.getEntityType()),
                () -> assertEquals("1", audit.getEntityReference()),
                () -> assertEquals("updated", audit.getDetails()),
                () -> assertEquals("comment-service", audit.getSourceService()),
                () -> assertEquals(2L, notification.getRecipientId()),
                () -> assertEquals(1L, notification.getActorId()),
                () -> assertEquals("COMMENT_REPLY", notification.getType()),
                () -> assertEquals("title", notification.getTitle()),
                () -> assertEquals("message", notification.getMessage()),
                () -> assertEquals(9L, notification.getRelatedId()),
                () -> assertEquals("COMMENT", notification.getRelatedType()),
                () -> assertEquals("reader@example.com", notification.getEmailTo()),
                () -> assertEquals("subject", notification.getEmailSubject()),
                () -> assertEquals("email", notification.getEmailMessage()),
                () -> assertEquals(3L, user.getUserId()),
                () -> assertEquals("reader", user.getUsername()),
                () -> assertEquals("reader@example.com", user.getEmail()),
                () -> assertEquals("Reader User", user.getFullName()),
                () -> assertEquals("/reader.png", user.getAvatarUrl()),
                () -> assertEquals("READER", user.getRole()),
                () -> assertEquals("done", message.getMessage()),
                () -> assertFalse(message.getSuccess()),
                () -> assertSame(notification, message.getData())
        );
    }

    @Test
    void mapperValidatorAndExceptions_ShouldHandleCommonBranches() {
        Comment comment = new Comment();
        comment.setCommentId(1L);
        comment.setPostId(2L);
        comment.setAuthorId(3L);
        comment.setParentCommentId(4L);
        comment.setContent("body");
        comment.setLikesCount(5);
        comment.setStatus(CommentStatus.APPROVED);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());

        CommentResponseDTO mapped = CommentMapper.toResponseDTO(comment);
        CommentValidator validator = new CommentValidator();
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<MessageResponseDTO> notFound = handler.handleResourceNotFoundException(new ResourceNotFoundException("missing"));
        ResponseEntity<MessageResponseDTO> global = handler.handleGlobalException(new RuntimeException("bad"));

        assertAll(
                () -> assertEquals(1L, mapped.getCommentId()),
                () -> assertEquals(1, CommentMapper.toResponseDTOList(List.of(comment)).size()),
                () -> assertNull(CommentMapper.toResponseDTO(null)),
                () -> assertTrue(CommentMapper.toResponseDTOList(null).isEmpty()),
                () -> assertTrue(validator.isValidLength("valid")),
                () -> assertFalse(validator.isValidLength(null)),
                () -> assertFalse(validator.isValidLength("   ")),
                () -> assertFalse(validator.isSpam(null)),
                () -> assertFalse(validator.isSpam("hello")),
                () -> assertTrue(validator.isSpam("http://a http://b http://c")),
                () -> assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode()),
                () -> assertEquals("missing", notFound.getBody().getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, global.getStatusCode()),
                () -> assertEquals("bad", global.getBody().getMessage())
        );
    }
}
