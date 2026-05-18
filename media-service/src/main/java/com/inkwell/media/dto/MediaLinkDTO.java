package com.inkwell.media.dto;

import jakarta.validation.constraints.NotNull;

public class MediaLinkDTO {

    @NotNull(message = "Post ID is required")
    private Long postId;

    // Default constructor
    public MediaLinkDTO() {}

    public MediaLinkDTO(Long postId) {
        this.postId = postId;
    }

    // Getters and Setters
    public Long getPostId() {
        return postId;
    }

    public void setPostId(Long postId) {
        this.postId = postId;
    }
}
