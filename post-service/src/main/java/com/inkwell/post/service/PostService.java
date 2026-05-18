package com.inkwell.post.service;

import com.inkwell.post.entity.Post;
import com.inkwell.post.dto.PostRequestDTO;
import com.inkwell.post.dto.PostResponseDTO;
import java.util.List;

public interface PostService {

    // Create and update
    Post createPost(PostRequestDTO request, Long authorId);
    Post updatePost(Long postId, PostRequestDTO request, Long userId);

    // Get methods
    Post getPostById(Long postId);
    Post getPostBySlug(String slug);
    List<Post> getPostsByAuthor(Long authorId);
    List<Post> getPublishedPosts();
    List<Post> searchPosts(String keyword);

    // Status management
    void publishPost(Long postId, Long authorId);
    void unpublishPost(Long postId, Long authorId);
    void deletePost(Long postId, Long userId, String userRole);

    // Interactions
    void incrementViews(Long postId);

    // Updated like methods with duplicate prevention
    String likePost(Long postId, Long userId);
    String unlikePost(Long postId, Long userId);
    boolean hasUserLikedPost(Long postId, Long userId);
    long getLikeCount(Long postId);

    // Count
    Long getPostCountByAuthor(Long authorId);

    // Stats
    java.util.Map<String, Object> getPlatformStats();
    java.util.Map<String, Object> getAuthorStats(Long authorId);

    // Helper methods
    PostResponseDTO convertToResponseDTO(Post post);
    PostResponseDTO convertToResponseDTOWithAuthor(Post post);
}
