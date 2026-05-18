package com.inkwell.media.service;

import com.inkwell.media.entity.Media;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface MediaService {

    // Upload media file to S3 and persist metadata
    Media uploadMedia(MultipartFile file, Long uploaderId, String altText);

    // Get media by ID
    Media getMediaById(Long mediaId);

    // Get all media uploaded by a specific user
    List<Media> getMediaByUploader(Long uploaderId);

    // Get all media linked to a specific post
    List<Media> getMediaByPost(Long postId);

    // Soft-delete media (sets isDeleted = true)
    void deleteMedia(Long mediaId);

    // Update alt text of a media file
    Media updateAltText(Long mediaId, String altText);

    // Link a media file to a post
    void linkToPost(Long mediaId, Long postId);

    // Unlink a media file from its post
    void unlinkFromPost(Long mediaId);

    // Unlink all media records from a deleted post
    void unlinkAllFromPost(Long postId);

    // Get all media (non-deleted)
    List<Media> getAllMedia();

    // Permanently delete all soft-deleted media and remove from S3
    void cleanupDeleted();
}
