package com.inkwell.comment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CommentSettingsDTO {

    @NotNull(message = "Moderation mode is required")
    private Boolean moderationRequired;

    @NotNull(message = "Edit window is required")
    @Min(value = 1, message = "Edit window must be at least 1 minute")
    private Integer editWindowMinutes;

    public Boolean getModerationRequired() {
        return moderationRequired;
    }

    public void setModerationRequired(Boolean moderationRequired) {
        this.moderationRequired = moderationRequired;
    }

    public Integer getEditWindowMinutes() {
        return editWindowMinutes;
    }

    public void setEditWindowMinutes(Integer editWindowMinutes) {
        this.editWindowMinutes = editWindowMinutes;
    }
}
