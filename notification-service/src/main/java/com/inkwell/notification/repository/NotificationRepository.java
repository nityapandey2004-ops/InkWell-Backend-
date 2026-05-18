package com.inkwell.notification.repository;

import com.inkwell.notification.entity.Notification;
import com.inkwell.notification.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
    
    List<Notification> findByRecipientIdAndIsReadOrderByCreatedAtDesc(Long recipientId, boolean isRead);
    
    int countByRecipientIdAndIsRead(Long recipientId, boolean isRead);
    
    List<Notification> findByType(NotificationType type);
    
    List<Notification> findByRelatedId(Long relatedId);
    
    @Modifying
    @Transactional
    void deleteByNotificationId(Long notificationId);
    
    @Modifying
    @Transactional
    @Query("DELETE FROM Notification n WHERE n.recipientId = :recipientId AND n.isRead = :isRead")
    void deleteByRecipientIdAndIsRead(@Param("recipientId") Long recipientId, @Param("isRead") boolean isRead);
    
    @Modifying
    @Transactional
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.recipientId = :recipientId AND n.isRead = false")
    void markAllAsReadByRecipientId(@Param("recipientId") Long recipientId);
}
