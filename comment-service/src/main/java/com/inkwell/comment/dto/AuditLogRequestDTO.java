package com.inkwell.comment.dto;

public class AuditLogRequestDTO {
    private Long actorId;
    private String actorName;
    private String actorRole;
    private String action;
    private String entityType;
    private String entityReference;
    private String details;
    private String sourceService;

    public AuditLogRequestDTO() {
    }

    public AuditLogRequestDTO(Long actorId, String actorName, String actorRole, String action, 
                             String entityType, String entityReference, String details, String sourceService) {
        this.actorId = actorId;
        this.actorName = actorName;
        this.actorRole = actorRole;
        this.action = action;
        this.entityType = entityType;
        this.entityReference = entityReference;
        this.details = details;
        this.sourceService = sourceService;
    }

    // Getters and Setters
    public Long getActorId() { return actorId; }
    public void setActorId(Long actorId) { this.actorId = actorId; }
    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }
    public String getActorRole() { return actorRole; }
    public void setActorRole(String actorRole) { this.actorRole = actorRole; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityReference() { return entityReference; }
    public void setEntityReference(String entityReference) { this.entityReference = entityReference; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getSourceService() { return sourceService; }
    public void setSourceService(String sourceService) { this.sourceService = sourceService; }
}
