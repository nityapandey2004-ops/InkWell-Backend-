package com.inkwell.notification.mapper;

import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.NotificationResponseDTO;
import com.inkwell.notification.entity.Notification;

public class NotificationMapper {

    private NotificationMapper() {
        // utility class
    }

    public static Notification toEntity(NotificationRequestDTO requestDTO) {
        if (requestDTO == null) {
            return null;
        }
        return Notification.builder()
                .recipientId(requestDTO.getRecipientId())
                .actorId(requestDTO.getActorId())
                .type(requestDTO.getType())
                .title(requestDTO.getTitle())
                .message(requestDTO.getMessage())
                .relatedId(requestDTO.getRelatedId())
                .relatedType(requestDTO.getRelatedType())
                .isRead(false)
                .build();
    }

    public static NotificationResponseDTO toResponseDTO(Notification notification) {
        if (notification == null) {
            return null;
        }
        return new NotificationResponseDTO(
                notification.getNotificationId(),
                notification.getRecipientId(),
                notification.getActorId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getRelatedId(),
                notification.getRelatedType(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
