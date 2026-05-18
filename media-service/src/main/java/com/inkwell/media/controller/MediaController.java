package com.inkwell.media.controller;

import com.inkwell.media.client.AuditClient;
import com.inkwell.media.dto.MediaAltTextUpdateDTO;
import com.inkwell.media.dto.AuditLogRequestDTO;
import com.inkwell.media.dto.MediaLinkDTO;
import com.inkwell.media.dto.MediaResponseDTO;
import com.inkwell.media.entity.Media;
import com.inkwell.media.mapper.MediaMapper;
import com.inkwell.media.security.JwtUtil;
import com.inkwell.media.service.MediaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {

    private static final Logger logger = LoggerFactory.getLogger(MediaController.class);

    private final MediaService mediaService;
    private final JwtUtil jwtUtil;
    private final AuditClient auditClient;
    private final com.inkwell.media.client.AuthClient authClient;

    @org.springframework.beans.factory.annotation.Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    private String getActorName(Long userId) {
        try {
            com.inkwell.media.dto.UserSummaryDTO user = authClient.getUserById(userId);
            return (user != null && user.getFullName() != null) ? user.getFullName()
                    : (user != null ? user.getUsername() : "Unknown");
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private Long getUserIdFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractUserId(authHeader.substring(7));
    }

    private String getRoleFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractRole(authHeader.substring(7));
    }

    private boolean canManageMedia(Media media, Long userId, String role) {
        return media.getUploaderId().equals(userId) || "ADMIN".equals(role);
    }

    private boolean hasInternalAccess(String serviceToken) {
        return serviceToken != null && serviceToken.equals(internalServiceToken);
    }

    // POST /api/media/upload - Upload a media file
    @PostMapping("/upload")
    public ResponseEntity<?> uploadMedia(
            @RequestParam("file") MultipartFile file,
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(value = "altText", required = false) String altText) {
        try {
            Long uploaderId = getUserIdFromToken(authHeader);
            if (uploaderId == null) {
                throw new IllegalArgumentException("Invalid authentication token");
            }
            Media media = mediaService.uploadMedia(file, uploaderId, altText);
            String role = getRoleFromToken(authHeader);
            auditClient.createAuditLog(
                    new AuditLogRequestDTO(uploaderId, getActorName(uploaderId), role, "MEDIA_UPLOAD", "MEDIA",
                            String.valueOf(media.getMediaId()), "Uploaded file: " + media.getFilename(),
                            "media-service"));

            MediaResponseDTO response = MediaMapper.toResponseDTO(media);

            Map<String, Object> result = new HashMap<>();
            result.put("message", "Media uploaded successfully");
            result.put("data", response);
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // GET /api/media/{id} - Get media by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getMediaById(@PathVariable Long id) {
        Media media = mediaService.getMediaById(id);
        MediaResponseDTO response = MediaMapper.toResponseDTO(media);
        return ResponseEntity.ok(response);
    }

    // GET /api/media/uploader/{uploaderId} - Get all media by uploader
    @GetMapping("/uploader/{uploaderId}")
    public ResponseEntity<?> getMediaByUploader(@PathVariable Long uploaderId,
            @RequestHeader("Authorization") String authHeader) {
        Long userId = getUserIdFromToken(authHeader);
        String role = getRoleFromToken(authHeader);
        if (userId == null || (!uploaderId.equals(userId) && !"ADMIN".equals(role))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You can only view your own media library unless you are an admin"));
        }
        List<Media> mediaList = mediaService.getMediaByUploader(uploaderId);
        List<MediaResponseDTO> response = MediaMapper.toResponseDTOList(mediaList);
        return ResponseEntity.ok(response);
    }

    // GET /api/media/post/{postId} - Get all media linked to a post
    @GetMapping("/post/{postId}")
    public ResponseEntity<?> getMediaByPost(@PathVariable Long postId) {
        List<Media> mediaList = mediaService.getMediaByPost(postId);
        List<MediaResponseDTO> response = MediaMapper.toResponseDTOList(mediaList);
        return ResponseEntity.ok(response);
    }

    // GET /api/media - Get all media (non-deleted)
    @GetMapping
    public ResponseEntity<?> getAllMedia(@RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(getRoleFromToken(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only admins can view all media"));
        }
        List<Media> mediaList = mediaService.getAllMedia();
        List<MediaResponseDTO> response = MediaMapper.toResponseDTOList(mediaList);
        return ResponseEntity.ok(response);
    }

    // PUT /api/media/{id}/alt-text - Update alt text
    @PutMapping("/{id}/alt-text")
    public ResponseEntity<?> updateAltText(@PathVariable Long id,
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody MediaAltTextUpdateDTO request) {
        Media existingMedia = mediaService.getMediaById(id);
        Long userId = getUserIdFromToken(authHeader);
        String role = getRoleFromToken(authHeader);
        if (userId == null || !canManageMedia(existingMedia, userId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You cannot modify this media item"));
        }
        Media media = mediaService.updateAltText(id, request.getAltText());
        MediaResponseDTO response = MediaMapper.toResponseDTO(media);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "Alt text updated successfully");
        result.put("data", response);
        return ResponseEntity.ok(result);
    }

    // POST /api/media/{id}/link - Link media to a post
    @PostMapping("/{id}/link")
    public ResponseEntity<?> linkToPost(@PathVariable Long id,
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody MediaLinkDTO request) {
        Media existingMedia = mediaService.getMediaById(id);
        Long userId = getUserIdFromToken(authHeader);
        String role = getRoleFromToken(authHeader);
        if (userId == null || !canManageMedia(existingMedia, userId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You cannot link this media item"));
        }
        mediaService.linkToPost(id, request.getPostId());

        Map<String, String> response = new HashMap<>();
        response.put("message", "Media linked to post successfully");
        return ResponseEntity.ok(response);
    }

    // POST /api/media/{id}/unlink - Unlink media from a post
    @PostMapping("/{id}/unlink")
    public ResponseEntity<?> unlinkFromPost(@PathVariable Long id,
            @RequestHeader("Authorization") String authHeader) {
        Media existingMedia = mediaService.getMediaById(id);
        Long userId = getUserIdFromToken(authHeader);
        String role = getRoleFromToken(authHeader);
        if (userId == null || !canManageMedia(existingMedia, userId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You cannot unlink this media item"));
        }
        mediaService.unlinkFromPost(id);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Media unlinked from post successfully");
        return ResponseEntity.ok(response);
    }

    // DELETE /api/media/{id} - Soft-delete media
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteMedia(@PathVariable Long id,
            @RequestHeader("Authorization") String authHeader) {
        Media existingMedia = mediaService.getMediaById(id);
        Long userId = getUserIdFromToken(authHeader);
        String role = getRoleFromToken(authHeader);
        if (userId == null || !canManageMedia(existingMedia, userId, role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You cannot delete this media item"));
        }
        mediaService.deleteMedia(id);
        auditClient.createAuditLog(new AuditLogRequestDTO(userId, getActorName(userId), role, "MEDIA_DELETE", "MEDIA",
                String.valueOf(id), "Soft-deleted media file", "media-service"));

        Map<String, String> response = new HashMap<>();
        response.put("message", "Media deleted successfully");
        return ResponseEntity.ok(response);
    }

    // POST /api/media/post/{postId}/unlink-all - Internal cleanup when a post is
    // deleted
    @PostMapping("/post/{postId}/unlink-all")
    public ResponseEntity<?> unlinkAllFromPost(@PathVariable Long postId,
            @RequestHeader(value = "X-Service-Token", required = false) String serviceToken) {
        if (!hasInternalAccess(serviceToken)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only internal services can unlink media by post"));
        }
        mediaService.unlinkAllFromPost(postId);
        return ResponseEntity.ok(Map.of("message", "Post media links removed successfully"));
    }

    // POST /api/media/cleanup - Permanently delete all soft-deleted media
    @PostMapping("/cleanup")
    public ResponseEntity<?> cleanupDeleted(@RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(getRoleFromToken(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only admins can run media cleanup"));
        }
        Long actorId = getUserIdFromToken(authHeader);
        String role = getRoleFromToken(authHeader);
        logger.info("AUDIT media_cleanup_triggered by actorId={}", actorId);
        mediaService.cleanupDeleted();
        if (actorId != null) {
            auditClient.createAuditLog(new AuditLogRequestDTO(
                    actorId,
                    getActorName(actorId),
                    role,
                    "MEDIA_CLEANUP",
                    "MEDIA",
                    "deleted-assets",
                    "Triggered permanent cleanup of soft-deleted media",
                    "media-service"));
        }

        Map<String, String> response = new HashMap<>();
        response.put("message", "Deleted media cleaned up successfully");
        return ResponseEntity.ok(response);
    }
}
