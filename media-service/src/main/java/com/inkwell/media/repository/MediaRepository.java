package com.inkwell.media.repository;

import com.inkwell.media.entity.Media;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface MediaRepository extends JpaRepository<Media, Long> {

    // Find media by uploader ID
    List<Media> findByUploaderId(Long uploaderId);

    // Find media by media ID
    Optional<Media> findByMediaId(Long mediaId);

    // Find media linked to a specific post
    List<Media> findByLinkedPostId(Long linkedPostId);

    // Find media by MIME type
    List<Media> findByMimeType(String mimeType);

    // Find media by deletion status
    List<Media> findByIsDeleted(Boolean isDeleted);

    // Count media uploaded by a specific user
    long countByUploaderId(Long uploaderId);

    // Delete media by media ID (hard delete for cleanup)
    @Modifying
    @Transactional
    void deleteByMediaId(Long mediaId);
}
