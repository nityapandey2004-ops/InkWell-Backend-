package com.inkwell.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MessageResponseDTO {
    private String message;
    private boolean success;
    private Object data;

    public MessageResponseDTO(String message, boolean success) {
        this(message, success, null);
    }
}
