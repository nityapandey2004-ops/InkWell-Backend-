package com.inkwell.post.client;

import com.inkwell.post.dto.AuditLogRequestDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "AUDIT-SERVICE")
public interface AuditClient {
    @PostMapping("/api/audit-logs")
    void createAuditLog(@RequestBody AuditLogRequestDTO request);
}
