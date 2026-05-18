package com.inkwell.audit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditLogRequestDTO {

    @NotNull(message = "Actor ID is required")
    private Long actorId;

    private String actorName;

    @NotBlank(message = "Actor role is required")
    private String actorRole;

    @NotBlank(message = "Action is required")
    private String action;

    @NotBlank(message = "Entity type is required")
    private String entityType;

    @NotBlank(message = "Entity reference is required")
    private String entityReference;

    private String details;

    @NotBlank(message = "Source service is required")
    private String sourceService;
}
