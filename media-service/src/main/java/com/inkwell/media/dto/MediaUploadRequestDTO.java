package com.inkwell.media.dto;

public class MediaUploadRequestDTO {

    private String altText;

    // Default constructor
    public MediaUploadRequestDTO() {}

    public MediaUploadRequestDTO(String altText) {
        this.altText = altText;
    }

    // Getters and Setters
    public String getAltText() {
        return altText;
    }

    public void setAltText(String altText) {
        this.altText = altText;
    }
}
