package com.inkwell.notification.service;

import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.NotificationResponseDTO;
import com.inkwell.notification.entity.Notification;

import java.util.List;

public interface NotificationService {
    
    // Dispatch
    NotificationResponseDTO send(NotificationRequestDTO requestDTO);
    void sendBulk(List<Long> recipientIds, String title, String message, String type);
    void sendEmail(String toEmail, String subject, String content);
    
    // Retrieval
    List<NotificationResponseDTO> getByRecipient(Long recipientId);
    NotificationResponseDTO getById(Long notificationId);
    int getUnreadCount(Long recipientId);
    List<NotificationResponseDTO> getAll();
    
    // State Management
    void markAsRead(Long notificationId);
    void markAllRead(Long recipientId);
    
    // Deletion
    void deleteNotification(Long notificationId);
    void deleteRead(Long recipientId);
}
