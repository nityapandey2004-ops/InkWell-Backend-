package com.inkwell.auth.client;

import com.inkwell.auth.dto.AuditLogRequestDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "AUDIT-SERVICE")
public interface AuditClient {

    @PostMapping("/api/audit-logs")
    void createAuditLog(@RequestBody AuditLogRequestDTO request);
}
