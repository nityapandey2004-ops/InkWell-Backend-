package com.inkwell.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponseDTO {
    private String message;
    private boolean success;
    private Object data;

    public MessageResponseDTO(String message, boolean success) {
        this.message = message;
        this.success = success;
    }
}
