package com.inkwell.media.serviceImpl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.inkwell.media.entity.Media;
import com.inkwell.media.exception.MediaNotFoundException;
import com.inkwell.media.exception.MediaUploadException;
import com.inkwell.media.repository.MediaRepository;
import com.inkwell.media.service.MediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MediaServiceImpl implements MediaService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp",
            "application/pdf"
    );

    private final MediaRepository mediaRepository;
    private final Cloudinary cloudinary;

    @Override
    public Media uploadMedia(MultipartFile file, Long uploaderId, String altText) {
        try {
            validateFile(file);

            // Generate a unique public ID for Cloudinary
            String originalName = file.getOriginalFilename();
            String publicId = "inkwell/" + UUID.randomUUID().toString();

            // Upload to Cloudinary
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "resource_type", "auto"
                    ));

            // Extract the secure URL and filename from Cloudinary response
            String url = (String) uploadResult.get("secure_url");
            String filename = (String) uploadResult.get("public_id");

            // Calculate size in KB
            Long sizeKb = file.getSize() / 1024;

            // Create and save media entity
            Media media = new Media();
            media.setUploaderId(uploaderId);
            media.setFilename(filename);
            media.setOriginalName(originalName);
            media.setUrl(url);
            media.setMimeType(file.getContentType());
            media.setSizeKb(sizeKb);
            media.setAltText(altText);
            media.setUploadedAt(LocalDateTime.now());
            media.setIsDeleted(false);

            return mediaRepository.save(media);

        } catch (IOException e) {
            throw new MediaUploadException("Failed to read file: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new MediaUploadException("Cloudinary upload failed: " + e.getMessage(), e);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size must not exceed 10MB");
        }
        if (file.getContentType() == null || !ALLOWED_CONTENT_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("Only JPEG, PNG, GIF, WebP, and PDF files are supported");
        }
    }

    @Override
    public Media getMediaById(Long mediaId) {
        return mediaRepository.findByMediaId(mediaId)
                .orElseThrow(() -> new MediaNotFoundException(mediaId));
    }

    @Override
    public List<Media> getMediaByUploader(Long uploaderId) {
        return mediaRepository.findByUploaderId(uploaderId);
    }

    @Override
    public List<Media> getMediaByPost(Long postId) {
        return mediaRepository.findByLinkedPostId(postId);
    }

    @Override
    public void deleteMedia(Long mediaId) {
        Media media = mediaRepository.findByMediaId(mediaId)
                .orElseThrow(() -> new MediaNotFoundException(mediaId));
        media.setIsDeleted(true);
        mediaRepository.save(media);
    }

    @Override
    public Media updateAltText(Long mediaId, String altText) {
        Media media = mediaRepository.findByMediaId(mediaId)
                .orElseThrow(() -> new MediaNotFoundException(mediaId));
        media.setAltText(altText);
        return mediaRepository.save(media);
    }

    @Override
    public void linkToPost(Long mediaId, Long postId) {
        Media media = mediaRepository.findByMediaId(mediaId)
                .orElseThrow(() -> new MediaNotFoundException(mediaId));
        media.setLinkedPostId(postId);
        mediaRepository.save(media);
    }

    @Override
    public void unlinkFromPost(Long mediaId) {
        Media media = mediaRepository.findByMediaId(mediaId)
                .orElseThrow(() -> new MediaNotFoundException(mediaId));
        media.setLinkedPostId(null);
        mediaRepository.save(media);
    }

    @Override
    public void unlinkAllFromPost(Long postId) {
        List<Media> mediaList = mediaRepository.findByLinkedPostId(postId);
        for (Media media : mediaList) {
            media.setLinkedPostId(null);
        }
        mediaRepository.saveAll(mediaList);
    }

    @Override
    public List<Media> getAllMedia() {
        return mediaRepository.findByIsDeleted(false);
    }

    @Override
    @Transactional
    public void cleanupDeleted() {
        List<Media> deletedMedia = mediaRepository.findByIsDeleted(true);

        for (Media media : deletedMedia) {
            // Delete from Cloudinary
            try {
                cloudinary.uploader().destroy(media.getFilename(), ObjectUtils.emptyMap());
            } catch (Exception e) {
                System.err.println("Failed to delete from Cloudinary: " + media.getFilename() + " - " + e.getMessage());
            }

            // Hard delete from database
            mediaRepository.deleteByMediaId(media.getMediaId());
        }
    }
}
