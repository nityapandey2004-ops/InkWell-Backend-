package com.inkwell.post.client;

import com.inkwell.post.dto.UserSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;

@FeignClient(name = "AUTH-SERVICE")
public interface AuthClient {

    @GetMapping("/api/auth/id/{userId}")
    UserSummaryDTO getUserById(@PathVariable("userId") Long userId);

    @GetMapping("/api/auth/followers/{authorId}")
    List<UserSummaryDTO> getFollowersByAuthor(@RequestHeader("X-Service-Token") String serviceToken,
                                              @PathVariable("authorId") Long authorId);
}
