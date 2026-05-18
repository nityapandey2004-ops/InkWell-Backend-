package com.inkwell.media.dto;

import java.time.LocalDateTime;

public class MediaResponseDTO {

    private Long mediaId;
    private Long uploaderId;
    private String filename;
    private String originalName;
    private String url;
    private String mimeType;
    private Long sizeKb;
    private String altText;
    private Long linkedPostId;
    private LocalDateTime uploadedAt;
    private Boolean isDeleted;

    // Default constructor
    public MediaResponseDTO() {}

    // All-args constructor
    public MediaResponseDTO(Long mediaId, Long uploaderId, String filename, String originalName,
                            String url, String mimeType, Long sizeKb, String altText,
                            Long linkedPostId, LocalDateTime uploadedAt, Boolean isDeleted) {
        this.mediaId = mediaId;
        this.uploaderId = uploaderId;
        this.filename = filename;
        this.originalName = originalName;
        this.url = url;
        this.mimeType = mimeType;
        this.sizeKb = sizeKb;
        this.altText = altText;
        this.linkedPostId = linkedPostId;
        this.uploadedAt = uploadedAt;
        this.isDeleted = isDeleted;
    }

    // Getters and Setters
    public Long getMediaId() {
        return mediaId;
    }

    public void setMediaId(Long mediaId) {
        this.mediaId = mediaId;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = uploaderId;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Long getSizeKb() {
        return sizeKb;
    }

    public void setSizeKb(Long sizeKb) {
        this.sizeKb = sizeKb;
    }

    public String getAltText() {
        return altText;
    }

    public void setAltText(String altText) {
        this.altText = altText;
    }

    public Long getLinkedPostId() {
        return linkedPostId;
    }

    public void setLinkedPostId(Long linkedPostId) {
        this.linkedPostId = linkedPostId;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Boolean getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }
}
