package com.inkwell.post.controller;

import com.inkwell.post.client.AuditClient;
import com.inkwell.post.client.AuthClient;
import com.inkwell.post.dto.AuditLogRequestDTO;
import com.inkwell.post.dto.UserSummaryDTO;
import com.inkwell.post.entity.Post;
import com.inkwell.post.entity.PostStatus;
import com.inkwell.post.service.PostService;
import com.inkwell.post.dto.PostRequestDTO;
import com.inkwell.post.dto.PostResponseDTO;
import com.inkwell.post.dto.MessageResponseDTO;
import com.inkwell.post.utils.JwtUtil;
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
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private static final Logger logger = LoggerFactory.getLogger(PostController.class);

    private final PostService postService;
    private final JwtUtil jwtUtil;
    private final AuditClient auditClient;
    private final AuthClient authClient;

    private String getActorName(Long userId) {
        try {
            UserSummaryDTO user = authClient.getUserById(userId);
            return user != null ? user.getFullName() : null;
        } catch (Exception e) {
            return null;
        }
    }

    // Extract user ID from JWT token
    private Long getUserIdFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7);
        return jwtUtil.extractUserId(token);
    }

    // Extract role from JWT token
    private String getUserRoleFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7);
        return jwtUtil.extractRole(token);
    }

    // POST /api/posts - Create a new post
    @PostMapping
    public ResponseEntity<?> createPost(@Valid @RequestBody PostRequestDTO request,
                                         @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponseDTO("Authentication required", false));
        }

        Long authorId = getUserIdFromToken(authHeader);
        String role = getUserRoleFromToken(authHeader);

        if (authorId == null || role == null || (!role.equals("AUTHOR") && !role.equals("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only authors can create posts. Your role: " + role, false));
        }

        Post post = postService.createPost(request, authorId);
        
        if (post.getStatus() == com.inkwell.post.entity.PostStatus.PUBLISHED) {
            auditClient.createAuditLog(new AuditLogRequestDTO(
                authorId, getActorName(authorId), role, "POST_CREATE", "POST",
                String.valueOf(post.getPostId()), "Created published post: " + post.getTitle(), "post-service"
            ));
        }

        PostResponseDTO response = postService.convertToResponseDTO(post);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponseDTO("Post created successfully", true, response));
    }

    // GET /api/posts/{id} - Get post by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getPostById(@PathVariable Long id) {
        Post post = postService.getPostById(id);

        PostResponseDTO response = postService.convertToResponseDTO(post);
        return ResponseEntity.ok(response);
    }

    // GET /api/posts/slug/{slug} - Get post by slug (SEO-friendly)
    @GetMapping("/slug/{slug}")
    public ResponseEntity<?> getPostBySlug(@PathVariable String slug, 
                                           @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Post post = postService.getPostBySlug(slug);

        if (post.getStatus() != PostStatus.PUBLISHED) {
            Long currentUserId = getUserIdFromToken(authHeader);
            if (currentUserId == null || !currentUserId.equals(post.getAuthorId())) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new MessageResponseDTO("Post not found", false));
            }
        }

        PostResponseDTO response = postService.convertToResponseDTO(post);
        return ResponseEntity.ok(response);
    }

    // GET /api/posts/author/{authorId} - Get all posts by author
    @GetMapping("/author/{authorId}")
    public ResponseEntity<?> getPostsByAuthor(@PathVariable Long authorId) {
        List<Post> posts = postService.getPostsByAuthor(authorId);
        List<PostResponseDTO> responses = posts.stream()
                .map(postService::convertToResponseDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // GET /api/posts/published - Get all published posts
    @GetMapping("/published")
    public ResponseEntity<?> getPublishedPosts() {
        List<Post> posts = postService.getPublishedPosts();
        List<PostResponseDTO> responses = posts.stream()
                .map(postService::convertToResponseDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // GET /api/posts/search?q=keyword - Search posts
    @GetMapping("/search")
    public ResponseEntity<?> searchPosts(@RequestParam String q) {
        List<Post> posts = postService.searchPosts(q);
        List<PostResponseDTO> responses = posts.stream()
                .map(postService::convertToResponseDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // PUT /api/posts/{id} - Update post
    @PutMapping("/{id}")
    public ResponseEntity<?> updatePost(@PathVariable Long id,
                                         @Valid @RequestBody PostRequestDTO request,
                                         @RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        String role = getUserRoleFromToken(authHeader);
        Post post = postService.updatePost(id, request, userId);

        if (post.getStatus() == com.inkwell.post.entity.PostStatus.PUBLISHED) {
            auditClient.createAuditLog(new AuditLogRequestDTO(
                userId, getActorName(userId), role, "POST_UPDATE", "POST",
                String.valueOf(id), "Updated published post: " + post.getTitle(), "post-service"
            ));
        }

        PostResponseDTO response = postService.convertToResponseDTO(post);
        return ResponseEntity.ok(new MessageResponseDTO("Post updated successfully", true, response));
    }

    // PUT /api/posts/{id}/publish - Publish post
    @PutMapping("/{id}/publish")
    public ResponseEntity<?> publishPost(@PathVariable Long id,
                                          @RequestHeader("Authorization") String authHeader) {
        Long authorId = getUserIdFromToken(authHeader);
        String role = getUserRoleFromToken(authHeader);
        postService.publishPost(id, authorId);

        auditClient.createAuditLog(new AuditLogRequestDTO(
            authorId, getActorName(authorId), role, "POST_PUBLISH", "POST",
            String.valueOf(id), "Published post", "post-service"
        ));

        return ResponseEntity.ok(new MessageResponseDTO("Post published successfully", true));
    }

    // PUT /api/posts/{id}/unpublish - Unpublish post
    @PutMapping("/{id}/unpublish")
    public ResponseEntity<?> unpublishPost(@PathVariable Long id,
                                            @RequestHeader("Authorization") String authHeader) {
        Long authorId = getUserIdFromToken(authHeader);
        String role = getUserRoleFromToken(authHeader);
        postService.unpublishPost(id, authorId);

        auditClient.createAuditLog(new AuditLogRequestDTO(
            authorId, getActorName(authorId), role, "POST_UNPUBLISH", "POST",
            String.valueOf(id), "Unpublished post", "post-service"
        ));

        return ResponseEntity.ok(new MessageResponseDTO("Post unpublished successfully", true));
    }

    // DELETE /api/posts/{id} - Delete post
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePost(@PathVariable Long id,
                                         @RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        String role = getUserRoleFromToken(authHeader);
        
        // Check status before deletion for auditing
        com.inkwell.post.entity.Post postToDelete = postService.getPostById(id);
        boolean wasPublished = postToDelete.getStatus() == com.inkwell.post.entity.PostStatus.PUBLISHED;
        
        postService.deletePost(id, userId, role);

        if (wasPublished) {
            auditClient.createAuditLog(new AuditLogRequestDTO(
                userId, getActorName(userId), role, "POST_DELETE", "POST",
                String.valueOf(id), "Deleted published post: " + postToDelete.getTitle(), "post-service"
            ));
        }

        return ResponseEntity.ok(new MessageResponseDTO("Post deleted successfully", true));
    }

    // POST /api/posts/{id}/like - Like a post (with duplicate check)
    @PostMapping("/{id}/like")
    public ResponseEntity<?> likePost(@PathVariable Long id,
                                       @RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        String result = postService.likePost(id, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("message", result);
        response.put("success", true);
        response.put("likesCount", postService.getLikeCount(id));

        return ResponseEntity.ok(response);
    }

    // POST /api/posts/{id}/unlike - Unlike a post
    @PostMapping("/{id}/unlike")
    public ResponseEntity<?> unlikePost(@PathVariable Long id,
                                         @RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        String result = postService.unlikePost(id, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("message", result);
        response.put("success", true);
        response.put("likesCount", postService.getLikeCount(id));

        return ResponseEntity.ok(response);
    }

    // GET /api/posts/{id}/has-liked - Check if user has liked a post
    @GetMapping("/{id}/has-liked")
    public ResponseEntity<?> hasUserLiked(@PathVariable Long id,
                                           @RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        boolean hasLiked = postService.hasUserLikedPost(id, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("hasLiked", hasLiked);
        response.put("likesCount", postService.getLikeCount(id));

        return ResponseEntity.ok(response);
    }

    // GET /api/posts/{id}/likes-count - Get like count for a post
    @GetMapping("/{id}/likes-count")
    public ResponseEntity<?> getLikeCount(@PathVariable Long id) {
        long likeCount = postService.getLikeCount(id);

        Map<String, Object> response = new HashMap<>();
        response.put("postId", id);
        response.put("likesCount", likeCount);

        return ResponseEntity.ok(response);
    }

    // POST /api/posts/{id}/view - Increment view count
    @PostMapping("/{id}/view")
    public ResponseEntity<?> incrementView(@PathVariable Long id) {
        postService.incrementViews(id);
        return ResponseEntity.ok(new MessageResponseDTO("View count incremented", true));
    }

    // GET /api/posts/count/author/{authorId} - Get post count by author
    @GetMapping("/count/author/{authorId}")
    public ResponseEntity<?> getPostCountByAuthor(@PathVariable Long authorId) {
        Long count = postService.getPostCountByAuthor(authorId);
        Map<String, Object> response = new HashMap<>();
        response.put("authorId", authorId);
        response.put("postCount", count);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/author-id")
    public ResponseEntity<Long> getPostAuthorId(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPostById(id).getAuthorId());
    }

    // GET /api/posts/{id}/exists - Check if post exists
    @GetMapping("/{id}/exists")
    public ResponseEntity<Boolean> postExists(@PathVariable Long id) {
        try {
            postService.getPostById(id);
            return ResponseEntity.ok(true);
        } catch (Exception e) {
            return ResponseEntity.ok(false);
        }
    }

    @GetMapping(value = "/sitemap.xml", produces = "application/xml")
    public ResponseEntity<String> getSitemap() {
        List<Post> posts = postService.getPublishedPosts();
        
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        
        String baseUrl = "http://localhost:5173";
        
        xml.append("  <url>\n    <loc>").append(baseUrl).append("/</loc>\n    <changefreq>daily</changefreq>\n    <priority>1.0</priority>\n  </url>\n");
        xml.append("  <url>\n    <loc>").append(baseUrl).append("/login</loc>\n    <changefreq>monthly</changefreq>\n    <priority>0.8</priority>\n  </url>\n");
        xml.append("  <url>\n    <loc>").append(baseUrl).append("/register</loc>\n    <changefreq>monthly</changefreq>\n    <priority>0.8</priority>\n  </url>\n");
        
        for (Post post : posts) {
            xml.append("  <url>\n");
            xml.append("    <loc>").append(baseUrl).append("/blog/").append(post.getSlug()).append("</loc>\n");
            if (post.getUpdatedAt() != null) {
                xml.append("    <lastmod>").append(post.getUpdatedAt().toLocalDate().toString()).append("</lastmod>\n");
            }
            xml.append("    <changefreq>weekly</changefreq>\n");
            xml.append("    <priority>0.9</priority>\n");
            xml.append("  </url>\n");
        }
        
        xml.append("</urlset>");
        
        return ResponseEntity.ok(xml.toString());
    }

    // GET /api/posts/stats/platform - Get platform-wide stats (Admin only)
    @GetMapping("/stats/platform")
    public ResponseEntity<?> getPlatformStats(@RequestHeader("Authorization") String authHeader) {
        String role = getUserRoleFromToken(authHeader);
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can view platform stats", false));
        }
        return ResponseEntity.ok(postService.getPlatformStats());
    }

    // GET /api/posts/stats/author/{authorId} - Get stats for a specific author
    @GetMapping("/stats/author/{authorId}")
    public ResponseEntity<?> getAuthorStats(@PathVariable Long authorId) {
        return ResponseEntity.ok(postService.getAuthorStats(authorId));
    }
}
