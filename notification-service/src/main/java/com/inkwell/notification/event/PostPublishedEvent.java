package com.inkwell.notification.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostPublishedEvent {
    private Long postId;
    private Long authorId;
    private String authorName;
    private String title;

    public PostPublishedEvent(Long postId, Long authorId, String title) {
        this.postId = postId;
        this.authorId = authorId;
        this.title = title;
    }
}
