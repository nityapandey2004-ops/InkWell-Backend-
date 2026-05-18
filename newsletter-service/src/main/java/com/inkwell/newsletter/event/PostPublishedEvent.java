package com.inkwell.newsletter.event;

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
}
