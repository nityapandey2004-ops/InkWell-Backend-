package com.inkwell.post.dto;

import com.inkwell.post.entity.Post;
import com.inkwell.post.exception.GlobalExceptionHandler;
import com.inkwell.post.exception.ResourceNotFoundException;
import com.inkwell.post.mapper.PostMapper;
import com.inkwell.post.utils.SlugGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PostDtoUtilityTest {

    @Test
    void postDtos_ShouldExposeAllFields() {
        LocalDateTime now = LocalDateTime.now();
        PostResponseDTO response = new PostResponseDTO(1L, 2L, "Title", "title", "content", "excerpt",
                "/image.png", com.inkwell.post.entity.PostStatus.PUBLISHED, 4, 5, 6, now, now, now);
        response.setAuthorUsername("author");
        response.setAuthorName("Author Name");
        response.setAuthorAvatar("/avatar.png");
        response.setCategories(List.of("Tech"));
        response.setTags(List.of("java"));

        PostRequestDTO request = new PostRequestDTO();
        request.setTitle("Title");
        request.setContent("content");
        request.setExcerpt("excerpt");
        request.setFeaturedImageUrl("/image.png");

        CategorySummaryDTO category = new CategorySummaryDTO();
        category.setCategoryId(10L);
        category.setName("Tech");

        TagSummaryDTO tag = new TagSummaryDTO();
        tag.setTagId(11L);
        tag.setName("Java");
        tag.setSlug("java");

        assertAll(
                () -> assertEquals(1L, response.getPostId()),
                () -> assertEquals(2L, response.getAuthorId()),
                () -> assertEquals("author", response.getAuthorUsername()),
                () -> assertEquals("Author Name", response.getAuthorName()),
                () -> assertEquals("/avatar.png", response.getAuthorAvatar()),
                () -> assertEquals("Title", response.getTitle()),
                () -> assertEquals("title", response.getSlug()),
                () -> assertEquals("content", response.getContent()),
                () -> assertEquals("excerpt", response.getExcerpt()),
                () -> assertEquals("/image.png", response.getFeaturedImageUrl()),
                () -> assertEquals(com.inkwell.post.entity.PostStatus.PUBLISHED, response.getStatus()),
                () -> assertEquals(4, response.getReadTimeMin()),
                () -> assertEquals(5, response.getViewCount()),
                () -> assertEquals(6, response.getLikesCount()),
                () -> assertEquals(now, response.getCreatedAt()),
                () -> assertEquals(now, response.getUpdatedAt()),
                () -> assertEquals(now, response.getPublishedAt()),
                () -> assertEquals(List.of("Tech"), response.getCategories()),
                () -> assertEquals(List.of("java"), response.getTags()),
                () -> assertEquals("Title", request.getTitle()),
                () -> assertEquals("content", request.getContent()),
                () -> assertEquals("excerpt", request.getExcerpt()),
                () -> assertEquals("/image.png", request.getFeaturedImageUrl()),
                () -> assertEquals(10L, category.getCategoryId()),
                () -> assertEquals("Tech", category.getName()),
                () -> assertEquals(11L, tag.getTagId()),
                () -> assertEquals("Java", tag.getName()),
                () -> assertEquals("java", tag.getSlug()),
                () -> assertArrayEquals(new PostStatus[]{PostStatus.DRAFT, PostStatus.PUBLISHED, PostStatus.ARCHIVED}, PostStatus.values())
        );
    }

    @Test
    void integrationDtos_ShouldExposeAllFields() {
        AuditLogRequestDTO audit = new AuditLogRequestDTO(1L, "actor", "ADMIN", "CREATE", "POST", "1", "details", "post-service");
        audit.setDetails("updated");

        NotificationRequestDTO notification = new NotificationRequestDTO();
        notification.setRecipientId(2L);
        notification.setActorId(1L);
        notification.setType("POST_PUBLISHED");
        notification.setTitle("title");
        notification.setMessage("message");
        notification.setRelatedId(9L);
        notification.setRelatedType("POST");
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
                () -> assertEquals("POST", audit.getEntityType()),
                () -> assertEquals("1", audit.getEntityReference()),
                () -> assertEquals("updated", audit.getDetails()),
                () -> assertEquals("post-service", audit.getSourceService()),
                () -> assertEquals(2L, notification.getRecipientId()),
                () -> assertEquals(1L, notification.getActorId()),
                () -> assertEquals("POST_PUBLISHED", notification.getType()),
                () -> assertEquals("title", notification.getTitle()),
                () -> assertEquals("message", notification.getMessage()),
                () -> assertEquals(9L, notification.getRelatedId()),
                () -> assertEquals("POST", notification.getRelatedType()),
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
    void mapperSlugAndExceptions_ShouldHandleCommonBranches() {
        Post post = new Post();
        post.setPostId(1L);
        post.setAuthorId(2L);
        post.setTitle("Hello World");
        post.setSlug("hello-world");
        post.setContent("content");
        post.setExcerpt("excerpt");
        post.setFeaturedImageUrl("/image.png");
        post.setStatus(com.inkwell.post.entity.PostStatus.PUBLISHED);
        post.setReadTimeMin(3);
        post.setViewCount(4);
        post.setLikesCount(5);
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());
        post.setPublishedAt(LocalDateTime.now());

        PostResponseDTO mapped = PostMapper.toResponseDTO(post);
        SlugGenerator slugGenerator = new SlugGenerator();
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<MessageResponseDTO> notFound = handler.handleResourceNotFoundException(new ResourceNotFoundException("missing"));
        ResponseEntity<MessageResponseDTO> global = handler.handleGlobalException(new RuntimeException("bad"));

        assertAll(
                () -> assertEquals(1L, mapped.getPostId()),
                () -> assertEquals(1, PostMapper.toResponseDTOList(List.of(post)).size()),
                () -> assertNull(PostMapper.toResponseDTO(null)),
                () -> assertTrue(PostMapper.toResponseDTOList(null).isEmpty()),
                () -> assertEquals("untitled", slugGenerator.generateSlug(null)),
                () -> assertEquals("untitled", slugGenerator.generateSlug("   ")),
                () -> assertEquals("cafe-au-lait-java", slugGenerator.generateSlug(" Café au lait & Java!!! ")),
                () -> assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode()),
                () -> assertEquals("missing", notFound.getBody().getMessage()),
                () -> assertEquals(HttpStatus.BAD_REQUEST, global.getStatusCode()),
                () -> assertEquals("bad", global.getBody().getMessage())
        );
    }
}
