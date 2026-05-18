package com.inkwell.newsletter.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

@Data
public class NewsletterCampaignDTO {
    
    @NotBlank(message = "Subject is required")
    private String subject;
    
    @NotBlank(message = "Content is required")
    private String content;
    
    private List<String> targetTags; // Optional tags to filter subscribers based on preferences
}
