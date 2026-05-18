package com.inkwell.comment.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "comment_settings")
public class CommentSettings {

    @Id
    private Long settingsId = 1L;

    private Boolean moderationRequired = false;

    private Integer editWindowMinutes = 15;

    public Long getSettingsId() {
        return settingsId;
    }

    public void setSettingsId(Long settingsId) {
        this.settingsId = settingsId;
    }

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
