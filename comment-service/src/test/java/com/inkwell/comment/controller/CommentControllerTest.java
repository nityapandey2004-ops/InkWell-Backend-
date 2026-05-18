package com.inkwell.comment.controller;

import com.inkwell.comment.client.AuditClient;
import com.inkwell.comment.client.AuthClient;
import com.inkwell.comment.dto.CommentRequestDTO;
import com.inkwell.comment.dto.CommentResponseDTO;
import com.inkwell.comment.entity.Comment;
import com.inkwell.comment.service.CommentService;
import com.inkwell.comment.utils.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentControllerTest {

    @Mock
    private CommentService commentService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditClient auditClient;

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private CommentController commentController;

    @Test
    void addComment_Success_ShouldReturnCreated() {
        String authHeader = "Bearer token";
        CommentRequestDTO request = new CommentRequestDTO();
        Comment comment = new Comment();
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(commentService.addComment(any(), anyLong())).thenReturn(comment);
        when(commentService.convertToResponseDTO(any())).thenReturn(new CommentResponseDTO());

        ResponseEntity<?> response = commentController.addComment(request, authHeader);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void getCommentsByPost_ShouldReturnList() {
        when(commentService.getTopLevelCommentsByPost(1L)).thenReturn(Arrays.asList(new Comment()));
        when(commentService.buildThreadedComments(any())).thenReturn(Arrays.asList(new CommentResponseDTO()));

        ResponseEntity<?> response = commentController.getCommentsByPost(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = (List<?>) response.getBody();
        assertEquals(1, body.size());
    }

    @Test
    void updateComment_ShouldReturnOk() {
        String authHeader = "Bearer token";
        Map<String, String> request = new HashMap<>();
        request.put("content", "Updated Content");
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(commentService.updateComment(anyLong(), anyString(), anyLong())).thenReturn(new Comment());
        when(commentService.convertToResponseDTO(any())).thenReturn(new CommentResponseDTO());

        ResponseEntity<?> response = commentController.updateComment(1L, request, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void deleteComment_ShouldReturnOk() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);

        ResponseEntity<?> response = commentController.deleteComment(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(commentService).deleteComment(1L, 1L);
    }

    @Test
    void approveComment_Admin_ShouldReturnOk() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");

        ResponseEntity<?> response = commentController.approveComment(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(commentService).approveComment(1L, 1L, "ADMIN");
    }

    @Test
    void likeComment_ShouldReturnOkWithCount() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(commentService.getCommentLikeCount(1L)).thenReturn(10L);

        ResponseEntity<?> response = commentController.likeComment(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals(10L, body.get("likesCount"));
    }

    @Test
    void getModerationQueue_Admin_ShouldReturnList() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(commentService.getPendingComments()).thenReturn(Arrays.asList(new Comment()));
        when(commentService.convertToResponseDTO(any())).thenReturn(new CommentResponseDTO());

        ResponseEntity<?> response = commentController.getModerationQueue(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(commentService).getPendingComments();
    }
}
