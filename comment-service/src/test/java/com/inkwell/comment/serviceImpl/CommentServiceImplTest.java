package com.inkwell.comment.serviceImpl;

import com.inkwell.comment.client.AuthClient;
import com.inkwell.comment.client.PostClient;
import com.inkwell.comment.dto.CommentRequestDTO;
import com.inkwell.comment.dto.CommentResponseDTO;
import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.entity.CommentSettings;
import com.inkwell.comment.entity.CommentStatus;
import com.inkwell.comment.exception.ResourceNotFoundException;
import com.inkwell.comment.repository.CommentLikeRepository;
import com.inkwell.comment.repository.CommentRepository;
import com.inkwell.comment.repository.CommentSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentLikeRepository commentLikeRepository;

    @Mock
    private CommentSettingsRepository commentSettingsRepository;

    @Mock
    private PostClient postClient;

    @Mock
    private AuthClient authClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private CommentServiceImpl commentService;

    private Comment comment;
    private CommentRequestDTO requestDTO;
    private CommentSettings settings;

    @BeforeEach
    void setUp() {
        comment = new Comment();
        comment.setCommentId(1L);
        comment.setPostId(1L);
        comment.setAuthorId(1L);
        comment.setContent("Test Comment");
        comment.setStatus(CommentStatus.APPROVED);
        comment.setCreatedAt(LocalDateTime.now());

        requestDTO = new CommentRequestDTO();
        requestDTO.setPostId(1L);
        requestDTO.setContent("Test Comment");

        settings = new CommentSettings();
        settings.setModerationRequired(false);
        settings.setEditWindowMinutes(15);
    }

    @Test
    void addComment_PostExists_ShouldSaveAndReturn() {
        when(postClient.postExists(1L)).thenReturn(true);
        when(commentSettingsRepository.findById(1L)).thenReturn(Optional.of(settings));
        when(commentRepository.save(any(Comment.class))).thenAnswer(i -> i.getArgument(0));

        Comment result = commentService.addComment(requestDTO, 1L);

        assertNotNull(result);
        assertEquals(CommentStatus.APPROVED, result.getStatus());
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    void addComment_PostNotFound_ShouldThrowException() {
        when(postClient.postExists(1L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> commentService.addComment(requestDTO, 1L));
    }

    @Test
    void updateComment_WithinWindow_ShouldUpdate() {
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentSettingsRepository.findById(1L)).thenReturn(Optional.of(settings));
        when(commentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Comment result = commentService.updateComment(1L, "Updated Content", 1L);

        assertEquals("Updated Content", result.getContent());
    }

    @Test
    void updateComment_AfterWindow_ShouldThrowException() {
        comment.setCreatedAt(LocalDateTime.now().minusMinutes(20));
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentSettingsRepository.findById(1L)).thenReturn(Optional.of(settings));

        assertThrows(RuntimeException.class, () -> commentService.updateComment(1L, "Updated", 1L));
    }

    @Test
    void approveComment_Admin_ShouldApprove() {
        comment.setStatus(CommentStatus.PENDING);
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));

        commentService.approveComment(1L, 2L, "ADMIN");

        assertEquals(CommentStatus.APPROVED, comment.getStatus());
        verify(commentRepository).save(comment);
    }

    @Test
    void likeComment_NotLiked_ShouldIncrement() {
        when(commentRepository.findById(1L)).thenReturn(Optional.of(comment));
        when(commentLikeRepository.existsByCommentIdAndUserId(1L, 2L)).thenReturn(false);

        commentService.likeComment(1L, 2L);

        verify(commentLikeRepository).save(any());
        verify(commentRepository).incrementLikesCount(1L);
    }

    @Test
    void getTopLevelCommentsByPost_ShouldReturnList() {
        when(commentRepository.findTopLevelByPostId(1L)).thenReturn(Arrays.asList(comment));

        List<Comment> result = commentService.getTopLevelCommentsByPost(1L);

        assertEquals(1, result.size());
    }

    @Test
    void buildThreadedComments_ShouldReturnThread() {
        Comment reply = new Comment();
        reply.setCommentId(2L);
        reply.setParentCommentId(1L);
        reply.setStatus(CommentStatus.APPROVED);

        when(commentRepository.findByParentCommentId(1L)).thenReturn(Arrays.asList(reply));

        List<CommentResponseDTO> result = commentService.buildThreadedComments(Arrays.asList(comment));

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getReplies().size());
    }
}
