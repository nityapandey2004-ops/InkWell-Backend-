package com.inkwell.comment.entity;

public enum CommentStatus {
    APPROVED,   // Visible to everyone
    PENDING,    // Waiting for moderation
    REJECTED,   // Rejected by moderator
    DELETED     // Soft deleted (keeps threading context)
}
