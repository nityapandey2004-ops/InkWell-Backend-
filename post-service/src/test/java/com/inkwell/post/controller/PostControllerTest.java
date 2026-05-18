package com.inkwell.post.controller;

import com.inkwell.post.client.AuditClient;
import com.inkwell.post.client.AuthClient;
import com.inkwell.post.dto.PostRequestDTO;
import com.inkwell.post.dto.PostResponseDTO;
import com.inkwell.post.entity.Post;
import com.inkwell.post.entity.PostStatus;
import com.inkwell.post.service.PostService;
import com.inkwell.post.utils.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostControllerTest {

    @Mock
    private PostService postService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditClient auditClient;

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private PostController postController;

    @Test
    void createPost_Success_ShouldReturnCreated() {
        String authHeader = "Bearer token";
        PostRequestDTO request = new PostRequestDTO();
        Post post = new Post();
        post.setStatus(PostStatus.DRAFT);
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(jwtUtil.extractRole(anyString())).thenReturn("AUTHOR");
        when(postService.createPost(any(), anyLong())).thenReturn(post);
        when(postService.convertToResponseDTO(any())).thenReturn(mock(PostResponseDTO.class));

        ResponseEntity<?> response = postController.createPost(request, authHeader);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void getPostById_Found_ShouldReturnOk() {
        Post post = new Post();
        when(postService.getPostById(1L)).thenReturn(post);
        when(postService.convertToResponseDTO(post)).thenReturn(mock(PostResponseDTO.class));

        ResponseEntity<?> response = postController.getPostById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getPublishedPosts_ShouldReturnList() {
        when(postService.getPublishedPosts()).thenReturn(Arrays.asList(new Post()));
        when(postService.convertToResponseDTO(any())).thenReturn(mock(PostResponseDTO.class));

        ResponseEntity<?> response = postController.getPublishedPosts();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = (List<?>) response.getBody();
        assertEquals(1, body.size());
    }

    @Test
    void publishPost_ShouldReturnOk() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(jwtUtil.extractRole(anyString())).thenReturn("AUTHOR");

        ResponseEntity<?> response = postController.publishPost(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(postService).publishPost(1L, 1L);
        verify(auditClient).createAuditLog(any());
    }

    @Test
    void deletePost_ShouldReturnOk() {
        String authHeader = "Bearer token";
        Post post = new Post();
        post.setStatus(PostStatus.DRAFT);
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(jwtUtil.extractRole(anyString())).thenReturn("AUTHOR");
        when(postService.getPostById(1L)).thenReturn(post);

        ResponseEntity<?> response = postController.deletePost(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(postService).deletePost(eq(1L), eq(1L), eq("AUTHOR"));
    }

    @Test
    void likePost_ShouldReturnOkWithCount() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(postService.likePost(1L, 1L)).thenReturn("Success");
        when(postService.getLikeCount(1L)).thenReturn(5L);

        ResponseEntity<?> response = postController.likePost(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals(5L, body.get("likesCount"));
    }

    @Test
    void getSitemap_ShouldReturnXml() {
        Post post = new Post();
        post.setSlug("test-slug");
        when(postService.getPublishedPosts()).thenReturn(Arrays.asList(post));

        ResponseEntity<String> response = postController.getSitemap();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("<loc>http://localhost:5173/blog/test-slug</loc>"));
    }
}
