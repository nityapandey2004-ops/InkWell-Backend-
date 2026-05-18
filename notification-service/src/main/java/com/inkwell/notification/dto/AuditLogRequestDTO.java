package com.inkwell.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class AuditLogRequestDTO {
    private Long actorId;
    private String actorName;
    private String actorRole;
    private String action;
    private String entityType;
    private String entityReference;
    private String details;
    private String sourceService;
}
