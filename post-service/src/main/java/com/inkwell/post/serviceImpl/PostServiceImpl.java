package com.inkwell.post.serviceImpl;

import com.inkwell.post.entity.Post;
import com.inkwell.post.entity.PostLike;
import com.inkwell.post.entity.PostStatus;
import com.inkwell.post.client.AuthClient;
import com.inkwell.post.client.CategoryClient;
import com.inkwell.post.client.CommentClient;
import com.inkwell.post.client.MediaClient;
import com.inkwell.post.repository.PostRepository;
import com.inkwell.post.repository.PostLikeRepository;
import com.inkwell.post.service.PostService;
import com.inkwell.post.dto.CategorySummaryDTO;
import com.inkwell.post.dto.PostRequestDTO;
import com.inkwell.post.dto.PostResponseDTO;
import com.inkwell.post.dto.TagSummaryDTO;
import com.inkwell.post.dto.UserSummaryDTO;
import com.inkwell.post.utils.SlugGenerator;
import com.inkwell.post.exception.ResourceNotFoundException;
import com.inkwell.post.mapper.PostMapper;
import com.inkwell.post.event.PostPublishedEvent;
import com.inkwell.post.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private static final Logger logger = LoggerFactory.getLogger(PostServiceImpl.class);

    private final PostRepository postRepository;

    private final SlugGenerator slugGenerator;

    private final PostLikeRepository postLikeRepository;

    private final AuthClient authClient;

    private final CategoryClient categoryClient;

    private final CommentClient commentClient;

    private final MediaClient mediaClient;

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    // OWASP HTML Sanitizer Policy
    // Allows basic formatting, images, links, blockquotes, lists, tables, code blocks
    private static final PolicyFactory POLICY = Sanitizers.FORMATTING
            .and(Sanitizers.LINKS)
            .and(Sanitizers.BLOCKS)
            .and(Sanitizers.IMAGES)
            .and(Sanitizers.STYLES)
            .and(Sanitizers.TABLES);

    // Calculate read time (200 words per minute)
    private int calculateReadTime(String content) {
        if (content == null || content.isEmpty()) {
            return 1;
        }
        // Remove HTML tags for word count
        String plainText = content.replaceAll("<[^>]*>", "");
        String[] words = plainText.split("\\s+");
        int wordCount = words.length;
        int readTime = Math.max(1, wordCount / 200);
        logger.debug("Calculated read time: {} minutes for {} words", readTime, wordCount);
        return readTime;
    }

    // Generate excerpt from content if not provided
    private String generateExcerpt(String content, int maxLength) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        String plainText = content.replaceAll("<[^>]*>", "");
        if (plainText.length() <= maxLength) {
            return plainText;
        }
        return plainText.substring(0, maxLength) + "...";
    }

    @Override
    @CacheEvict(value = "publishedPosts", allEntries = true)
    public Post createPost(PostRequestDTO request, Long authorId) {
        logger.info("Creating new post for author: {}", authorId);

        // Generate slug from title
        String baseSlug = slugGenerator.generateSlug(request.getTitle());
        String finalSlug = baseSlug;
        int counter = 1;

        // Ensure slug is unique
        while (postRepository.findBySlug(finalSlug).isPresent()) {
            finalSlug = baseSlug + "-" + counter;
            counter++;
        }

        Post post = new Post();
        post.setTitle(request.getTitle());
        post.setSlug(finalSlug);
        
        // Sanitize HTML content
        String sanitizedContent = POLICY.sanitize(request.getContent());
        post.setContent(sanitizedContent);
        
        post.setAuthorId(authorId);
        post.setStatus(PostStatus.DRAFT);
        post.setReadTimeMin(calculateReadTime(sanitizedContent));
        post.setViewCount(0);
        post.setLikesCount(0);
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());

        // Set excerpt if provided, else generate from content
        if (request.getExcerpt() != null && !request.getExcerpt().isEmpty()) {
            post.setExcerpt(request.getExcerpt());
        } else {
            post.setExcerpt(generateExcerpt(sanitizedContent, 200));
        }

        post.setFeaturedImageUrl(request.getFeaturedImageUrl());

        Post savedPost = postRepository.save(post);
        logger.info("Post created successfully with ID: {}", savedPost.getPostId());
        return savedPost;
    }

    @Override
    @CacheEvict(value = "publishedPosts", allEntries = true)
    public Post updatePost(Long postId, PostRequestDTO request, Long userId) {
        logger.info("Updating post: {} by user: {}", postId, userId);

        Post post = getPostById(postId);

        // Check if user is the author
        if (!post.getAuthorId().equals(userId)) {
            throw new ResourceNotFoundException("You can only edit your own posts");
        }

        // Update fields
        if (request.getTitle() != null && !request.getTitle().equals(post.getTitle())) {
            String newSlug = slugGenerator.generateSlug(request.getTitle());
            post.setSlug(newSlug);
            post.setTitle(request.getTitle());
        }

        if (request.getContent() != null) {
            String sanitizedContent = POLICY.sanitize(request.getContent());
            post.setContent(sanitizedContent);
            post.setReadTimeMin(calculateReadTime(sanitizedContent));
        }

        if (request.getExcerpt() != null) {
            post.setExcerpt(request.getExcerpt());
        }

        if (request.getFeaturedImageUrl() != null) {
            post.setFeaturedImageUrl(request.getFeaturedImageUrl());
        }

        post.setUpdatedAt(LocalDateTime.now());

        Post updatedPost = postRepository.save(post);
        logger.info("Post updated successfully: {}", postId);
        return updatedPost;
    }

    @Override
    public Post getPostById(Long postId) {
        logger.debug("Fetching post by ID: {}", postId);
        return postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with ID: " + postId));
    }

    @Override
    public Post getPostBySlug(String slug) {
        logger.debug("Fetching post by slug: {}", slug);
        return postRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with slug: " + slug));
    }

    @Override
    public List<Post> getPostsByAuthor(Long authorId) {
        logger.debug("Fetching posts by author: {}", authorId);
        return postRepository.findByAuthorIdOrderByCreatedAtDesc(authorId);
    }

    @Override
    @Cacheable(value = "publishedPosts", key = "'all'")
    public List<Post> getPublishedPosts() {
        logger.debug("Fetching all published posts");
        return postRepository.findPublishedOrderByPublishedAtDesc();
    }

    @Override
    public List<Post> searchPosts(String keyword) {
        logger.debug("Searching posts with keyword: {}", keyword);
        return postRepository.searchByTitle(keyword);
    }

    @Override
    @CacheEvict(value = "publishedPosts", allEntries = true)
    public void publishPost(Long postId, Long authorId) {
        logger.info("Publishing post: {} by author: {}", postId, authorId);

        Post post = getPostById(postId);

        if (!post.getAuthorId().equals(authorId)) {
            throw new ResourceNotFoundException("You can only publish your own posts");
        }

        if (post.getStatus() == PostStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Post is already published");
        }

        post.setStatus(PostStatus.PUBLISHED);
        post.setPublishedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());

        postRepository.save(post);
        logger.info("Post published successfully: {}", postId);

        // TRIGGER RABBITMQ EVENT FOR POST PUBLISHED
        try {
            String authorName = "An author";
            try {
                UserSummaryDTO author = authClient.getUserById(authorId);
                if (author != null) authorName = author.getFullName();
            } catch (Exception e) {
                logger.warn("Could not fetch author name for event: {}", e.getMessage());
            }

            PostPublishedEvent event = new PostPublishedEvent(postId, authorId, authorName, post.getTitle());
            rabbitTemplate.convertAndSend(RabbitMQConfig.POST_EXCHANGE, "post.published", event);
            logger.info("PostPublishedEvent sent to RabbitMQ for post: {}", postId);
        } catch (Exception e) {
            // Don't fail the publish operation if messaging is down
            logger.error("Failed to send PostPublishedEvent for post: {} - Error: {}", postId, e.getMessage());
        }
    }

    @Override
    @CacheEvict(value = "publishedPosts", allEntries = true)
    public void unpublishPost(Long postId, Long authorId) {
        logger.info("Unpublishing post: {} by author: {}", postId, authorId);

        Post post = getPostById(postId);

        if (!post.getAuthorId().equals(authorId)) {
            throw new ResourceNotFoundException("You can only unpublish your own posts");
        }

        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Only published posts can be unpublished");
        }

        post.setStatus(PostStatus.UNPUBLISHED);
        post.setUpdatedAt(LocalDateTime.now());

        postRepository.save(post);
        logger.info("Post unpublished successfully: {}", postId);
    }

    @Override
    @CacheEvict(value = "publishedPosts", allEntries = true)
    public void deletePost(Long postId, Long userId, String userRole) {
        logger.info("Deleting post: {} by user: {} (role: {})", postId, userId, userRole);

        Post post = getPostById(postId);

        // Check if user is author OR admin
        boolean isAuthor = post.getAuthorId().equals(userId);
        boolean isAdmin = "ADMIN".equals(userRole);

        if (!isAuthor && !isAdmin) {
            throw new ResourceNotFoundException("You can only delete your own posts");
        }

        commentClient.deleteCommentsByPost(internalServiceToken, postId);
        mediaClient.unlinkAllByPost(internalServiceToken, postId);
        postRepository.delete(post);
        logger.info("Post deleted successfully: {}", postId);
    }

    @Override
    public void incrementViews(Long postId) {
        logger.debug("Incrementing view count for post: {}", postId);
        postRepository.incrementViewCount(postId);
    }

    @Override
    public String likePost(Long postId, Long userId) {
        logger.info("User: {} trying to like post: {}", userId, postId);

        // Check if post exists
        Post post = getPostById(postId);

        // Check if user already liked this post
        if (postLikeRepository.existsByPostIdAndUserId(postId, userId)) {
            logger.warn("User: {} already liked post: {}", userId, postId);
            return "You have already liked this post";
        }

        // Create new like record
        PostLike postLike = new PostLike();
        postLike.setPostId(postId);
        postLike.setUserId(userId);
        postLikeRepository.save(postLike);

        // Increment likes count atomically
        postRepository.incrementLikesCount(postId);

        logger.info("User: {} liked post: {} successfully", userId, postId);
        return "Post liked successfully";
    }

    @Override
    public String unlikePost(Long postId, Long userId) {
        logger.info("User: {} trying to unlike post: {}", userId, postId);

        // Check if post exists
        Post post = getPostById(postId);

        // Check if user has liked this post
        if (!postLikeRepository.existsByPostIdAndUserId(postId, userId)) {
            logger.warn("User: {} has not liked post: {}", userId, postId);
            return "You have not liked this post";
        }

        // Delete the like record
        postLikeRepository.deleteByPostIdAndUserId(postId, userId);

        // Decrement likes count atomically
        postRepository.decrementLikesCount(postId);

        logger.info("User: {} unliked post: {} successfully", userId, postId);
        return "Post unliked successfully";
    }

    @Override
    public boolean hasUserLikedPost(Long postId, Long userId) {
        return postLikeRepository.existsByPostIdAndUserId(postId, userId);
    }

    @Override
    public long getLikeCount(Long postId) {
        return postLikeRepository.countByPostId(postId);
    }

    @Override
    public Long getPostCountByAuthor(Long authorId) {
        logger.debug("Counting posts for author: {}", authorId);
        return postRepository.countByAuthorId(authorId);
    }

    @Override
    public java.util.Map<String, Object> getPlatformStats() {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalPosts", postRepository.count());
        stats.put("totalViews", java.util.Optional.ofNullable(postRepository.sumTotalViews()).orElse(0L));
        stats.put("totalLikes", java.util.Optional.ofNullable(postRepository.sumTotalLikes()).orElse(0L));
        
        // Top 5 most viewed posts
        List<PostResponseDTO> topPosts = postRepository.findAll().stream()
                .sorted((a, b) -> b.getViewCount().compareTo(a.getViewCount()))
                .limit(5)
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
        stats.put("topPosts", topPosts);
        
        return stats;
    }

    @Override
    public java.util.Map<String, Object> getAuthorStats(Long authorId) {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("authorId", authorId);
        stats.put("totalPosts", postRepository.countByAuthorId(authorId));
        stats.put("totalViews", java.util.Optional.ofNullable(postRepository.sumTotalViewsByAuthor(authorId)).orElse(0L));
        stats.put("totalLikes", java.util.Optional.ofNullable(postRepository.sumTotalLikesByAuthor(authorId)).orElse(0L));
        return stats;
    }

    @Override
    public PostResponseDTO convertToResponseDTO(Post post) {
        PostResponseDTO dto = PostMapper.toResponseDTO(post);
        enrichAuthor(dto, post.getAuthorId());
        enrichTaxonomy(dto, post.getPostId());
        return dto;
    }

    @Override
    public PostResponseDTO convertToResponseDTOWithAuthor(Post post) {
        PostResponseDTO dto = convertToResponseDTO(post);
        return dto;
    }

    private void enrichAuthor(PostResponseDTO dto, Long authorId) {
        try {
            UserSummaryDTO author = authClient.getUserById(authorId);
            if (author != null) {
                dto.setAuthorUsername(author.getUsername());
                dto.setAuthorName(author.getFullName());
                dto.setAuthorAvatar(author.getAvatarUrl());
                return;
            }
        } catch (Exception exception) {
            logger.warn("Unable to enrich post author {}: {}", authorId, exception.getMessage());
        }

        dto.setAuthorUsername("user" + authorId);
        dto.setAuthorName("Author " + authorId);
        dto.setAuthorAvatar(null);
    }

    private void enrichTaxonomy(PostResponseDTO dto, Long postId) {
        try {
            List<String> categories = categoryClient.getCategoriesByPost(postId).stream()
                    .map(CategorySummaryDTO::getName)
                    .collect(Collectors.toList());
            dto.setCategories(categories);
        } catch (Exception exception) {
            logger.warn("Unable to enrich post categories for {}: {}", postId, exception.getMessage());
            dto.setCategories(Collections.emptyList());
        }

        try {
            List<String> tags = categoryClient.getTagsByPost(postId).stream()
                    .map(tag -> tag.getSlug() != null && !tag.getSlug().isBlank() ? tag.getSlug() : tag.getName())
                    .collect(Collectors.toList());
            dto.setTags(tags);
        } catch (Exception exception) {
            logger.warn("Unable to enrich post tags for {}: {}", postId, exception.getMessage());
            dto.setTags(Collections.emptyList());
        }
    }
}
