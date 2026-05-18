package com.inkwell.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class BulkNotificationRequestDTO {
    
    @NotEmpty(message = "Recipient list cannot be empty")
    private List<Long> recipientIds;
    
    @NotBlank(message = "Title is required")
    private String title;
    
    @NotBlank(message = "Message is required")
    private String message;
}
