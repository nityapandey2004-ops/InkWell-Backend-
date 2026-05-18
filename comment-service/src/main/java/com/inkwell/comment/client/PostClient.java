package com.inkwell.comment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.Map;

@FeignClient(name = "POST-SERVICE")
public interface PostClient {

    @GetMapping("/api/posts/{id}")
    Map<String, Object> getPostById(@PathVariable("id") Long id);

    @GetMapping("/api/posts/{id}/author-id")
    Long getPostAuthorId(@PathVariable("id") Long id);

    @GetMapping("/api/posts/{id}/exists")
    boolean postExists(@PathVariable("id") Long id);
}
