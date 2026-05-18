package com.inkwell.post.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "COMMENT-SERVICE")
public interface CommentClient {

    @DeleteMapping("/api/comments/post/{postId}")
    void deleteCommentsByPost(@RequestHeader("X-Service-Token") String serviceToken,
                              @PathVariable("postId") Long postId);
}
