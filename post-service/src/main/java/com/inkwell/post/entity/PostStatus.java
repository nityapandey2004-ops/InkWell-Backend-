package com.inkwell.post.entity;

public enum PostStatus {
    DRAFT,       // Only visible to author
    PUBLISHED,   // Publicly visible
    UNPUBLISHED, // Hidden from public, but author can see
    ARCHIVED     // Old posts, not shown in feeds
}
