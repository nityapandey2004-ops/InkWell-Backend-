package com.inkwell.auth.client;

import com.inkwell.auth.dto.NotificationRequestDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "NOTIFICATION-SERVICE")
public interface NotificationClient {

    @PostMapping("/api/notifications")
    void sendNotification(@RequestHeader("X-Service-Token") String serviceToken,
                          @RequestBody NotificationRequestDTO request);
}
