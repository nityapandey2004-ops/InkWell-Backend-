package com.inkwell.comment.client;

import com.inkwell.comment.dto.UserSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "AUTH-SERVICE")
public interface AuthClient {

    @GetMapping("/api/auth/id/{userId}")
    UserSummaryDTO getUserById(@PathVariable("userId") Long userId);

    @GetMapping("/api/auth/summary/{username}")
    UserSummaryDTO getUserByUsername(@PathVariable("username") String username);
}
