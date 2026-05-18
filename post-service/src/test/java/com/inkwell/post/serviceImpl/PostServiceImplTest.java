package com.inkwell.post.serviceImpl;

import com.inkwell.post.client.AuthClient;
import com.inkwell.post.client.CategoryClient;
import com.inkwell.post.client.CommentClient;
import com.inkwell.post.client.MediaClient;
import com.inkwell.post.dto.PostRequestDTO;
import com.inkwell.post.dto.PostResponseDTO;
import com.inkwell.post.entity.Post;
import com.inkwell.post.entity.PostStatus;
import com.inkwell.post.exception.ResourceNotFoundException;
import com.inkwell.post.repository.PostLikeRepository;
import com.inkwell.post.repository.PostRepository;
import com.inkwell.post.utils.SlugGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceImplTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private PostLikeRepository postLikeRepository;

    @Mock
    private SlugGenerator slugGenerator;

    @Mock
    private AuthClient authClient;

    @Mock
    private CategoryClient categoryClient;

    @Mock
    private CommentClient commentClient;

    @Mock
    private MediaClient mediaClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private PostServiceImpl postService;

    private Post post;
    private PostRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        post = new Post();
        post.setPostId(1L);
        post.setAuthorId(1L);
        post.setTitle("Test Post");
        post.setSlug("test-post");
        post.setContent("Test Content");
        post.setStatus(PostStatus.DRAFT);

        requestDTO = new PostRequestDTO();
        requestDTO.setTitle("Test Post");
        requestDTO.setContent("Test Content");
    }

    @Test
    void createPost_ShouldSaveAndReturnPost() {
        when(slugGenerator.generateSlug(anyString())).thenReturn("test-post");
        when(postRepository.findBySlug(anyString())).thenReturn(Optional.empty());
        when(postRepository.save(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Post result = postService.createPost(requestDTO, 1L);

        assertNotNull(result);
        assertEquals("test-post", result.getSlug());
        assertEquals(PostStatus.DRAFT, result.getStatus());
        verify(postRepository).save(any(Post.class));
    }

    @Test
    void updatePost_ShouldUpdateFieldsAndReturn() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(postRepository.save(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        requestDTO.setTitle("Updated Title");
        when(slugGenerator.generateSlug("Updated Title")).thenReturn("updated-title");

        Post result = postService.updatePost(1L, requestDTO, 1L);

        assertEquals("Updated Title", result.getTitle());
        assertEquals("updated-title", result.getSlug());
    }

    @Test
    void updatePost_NotAuthor_ShouldThrowException() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        assertThrows(ResourceNotFoundException.class, () -> postService.updatePost(1L, requestDTO, 2L));
    }

    @Test
    void getPostById_Found_ShouldReturnPost() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        Post result = postService.getPostById(1L);

        assertEquals(1L, result.getPostId());
    }

    @Test
    void getPostById_NotFound_ShouldThrowException() {
        when(postRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> postService.getPostById(1L));
    }

    @Test
    void publishPost_ShouldUpdateStatusAndSendEvent() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        postService.publishPost(1L, 1L);

        assertEquals(PostStatus.PUBLISHED, post.getStatus());
        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), (Object) any());
    }

    @Test
    void deletePost_ShouldUnlinkMediaAndCommentsThenDelete() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        postService.deletePost(1L, 1L, "AUTHOR");

        verify(commentClient).deleteCommentsByPost(any(), eq(1L));
        verify(mediaClient).unlinkAllByPost(any(), eq(1L));
        verify(postRepository).delete(post);
    }

    @Test
    void likePost_FirstTime_ShouldSaveLikeAndIncrementCount() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(postLikeRepository.existsByPostIdAndUserId(1L, 2L)).thenReturn(false);

        String result = postService.likePost(1L, 2L);

        assertEquals("Post liked successfully", result);
        verify(postLikeRepository).save(any());
        verify(postRepository).incrementLikesCount(1L);
    }

    @Test
    void likePost_AlreadyLiked_ShouldReturnMessage() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(postLikeRepository.existsByPostIdAndUserId(1L, 2L)).thenReturn(true);

        String result = postService.likePost(1L, 2L);

        assertEquals("You have already liked this post", result);
        verify(postLikeRepository, never()).save(any());
    }

    @Test
    void convertToResponseDTO_ShouldEnrichAuthorAndTaxonomy() {
        when(authClient.getUserById(1L)).thenReturn(null);
        when(categoryClient.getCategoriesByPost(1L)).thenReturn(Collections.emptyList());
        when(categoryClient.getTagsByPost(1L)).thenReturn(Collections.emptyList());

        PostResponseDTO result = postService.convertToResponseDTO(post);

        assertNotNull(result);
        assertEquals("Author 1", result.getAuthorName());
        assertTrue(result.getCategories().isEmpty());
    }
}
