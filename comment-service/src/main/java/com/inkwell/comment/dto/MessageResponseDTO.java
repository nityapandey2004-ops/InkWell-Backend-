package com.inkwell.comment.dto;

public class MessageResponseDTO {
    private String message;
    private Boolean success;
    private Object data;

    public MessageResponseDTO(String message, Boolean success) {
        this.message = message;
        this.success = success;
    }

    public MessageResponseDTO(String message, Boolean success, Object data) {
        this.message = message;
        this.success = success;
        this.data = data;
    }

    // Getters and Setters
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }
}
