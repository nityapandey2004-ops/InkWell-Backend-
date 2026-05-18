package com.inkwell.post.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "MEDIA-SERVICE")
public interface MediaClient {

    @PostMapping("/api/media/post/{postId}/unlink-all")
    void unlinkAllByPost(@RequestHeader("X-Service-Token") String serviceToken,
                         @PathVariable("postId") Long postId);
}
