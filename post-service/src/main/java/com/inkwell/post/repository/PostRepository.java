package com.inkwell.post.repository;

import com.inkwell.post.entity.Post;
import com.inkwell.post.entity.PostStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    // Find by postId (explicit method as per spec, equivalent to findById)
    Optional<Post> findByPostId(Long postId);

    // Find by slug (SEO-friendly URL)
    Optional<Post> findBySlug(String slug);

    // Find all posts by author
    List<Post> findByAuthorId(Long authorId);

    // Find posts by status
    List<Post> findByStatus(PostStatus status);

    // Find published posts ordered by published date (newest first)
    @Query("SELECT p FROM Post p WHERE p.status = 'PUBLISHED' ORDER BY p.publishedAt DESC")
    List<Post> findPublishedOrderByPublishedAtDesc();

    // Find author's posts ordered by created date
    List<Post> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    // Search posts by title and content (case insensitive)
    @Query("""
            SELECT p FROM Post p
            WHERE p.status = 'PUBLISHED'
              AND (
                LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(p.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    List<Post> searchByTitle(@Param("keyword") String keyword);

    // Count posts by author
    Long countByAuthorId(Long authorId);

    // Increment view count atomically
    @Modifying
    @Transactional
    @Query("UPDATE Post p SET p.viewCount = p.viewCount + 1 WHERE p.postId = :postId")
    void incrementViewCount(@Param("postId") Long postId);

    // Increment likes count atomically
    @Modifying
    @Transactional
    @Query("UPDATE Post p SET p.likesCount = p.likesCount + 1 WHERE p.postId = :postId")
    void incrementLikesCount(@Param("postId") Long postId);

    // Decrement likes count atomically
    @Modifying
    @Transactional
    @Query("UPDATE Post p SET p.likesCount = p.likesCount - 1 WHERE p.postId = :postId")
    void decrementLikesCount(@Param("postId") Long postId);

    // Get published posts by author
    List<Post> findByAuthorIdAndStatus(Long authorId, PostStatus status);

    @Query("SELECT SUM(p.viewCount) FROM Post p")
    Long sumTotalViews();

    @Query("SELECT SUM(p.likesCount) FROM Post p")
    Long sumTotalLikes();

    @Query("SELECT SUM(p.viewCount) FROM Post p WHERE p.authorId = :authorId")
    Long sumTotalViewsByAuthor(@Param("authorId") Long authorId);

    @Query("SELECT SUM(p.likesCount) FROM Post p WHERE p.authorId = :authorId")
    Long sumTotalLikesByAuthor(@Param("authorId") Long authorId);
}
