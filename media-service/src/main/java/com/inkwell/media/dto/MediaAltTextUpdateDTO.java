package com.inkwell.media.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class MediaAltTextUpdateDTO {

    @NotBlank(message = "Alt text is required")
    @Size(max = 255, message = "Alt text must not exceed 255 characters")
    private String altText;

    // Default constructor
    public MediaAltTextUpdateDTO() {}

    public MediaAltTextUpdateDTO(String altText) {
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
