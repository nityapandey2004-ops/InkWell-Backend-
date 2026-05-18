package com.inkwell.payment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

@FeignClient(name = "AUTH-SERVICE")
public interface AuthClient {

    @PutMapping("/api/auth/role/{userId}")
    void changeUserRole(@PathVariable("userId") Long userId,
                        @RequestHeader("X-Service-Token") String serviceToken,
                        @RequestBody Map<String, String> roleRequest);

    @org.springframework.web.bind.annotation.GetMapping("/api/auth/id/{userId}")
    Map<String, Object> getUserById(@PathVariable("userId") Long userId);
}
