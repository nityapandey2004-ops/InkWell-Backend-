package com.inkwell.notification.listener;

import com.inkwell.notification.config.RabbitMQConfig;
import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.UserSummaryDTO;
import com.inkwell.notification.entity.NotificationType;
import com.inkwell.notification.event.PostPublishedEvent;
import com.inkwell.notification.service.NotificationService;
import com.inkwell.notification.client.AuthClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private static final Logger logger = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;
    private final AuthClient authClient;

    @Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_COMMENT_QUEUE)
    public void handleCommentNotification(NotificationRequestDTO request) {
        logger.info("Received comment notification for recipient: {}", request.getRecipientId());
        try {
            notificationService.send(request);
        } catch (Exception e) {
            logger.error("Failed to process comment notification: {}", e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_POST_QUEUE)
    public void handlePostPublished(PostPublishedEvent event) {
        logger.info("Received PostPublishedEvent for post: {}", event.getPostId());
        try {
            List<UserSummaryDTO> followers = authClient.getFollowersByAuthor(internalServiceToken, event.getAuthorId());
            for (UserSummaryDTO follower : followers) {
                NotificationRequestDTO request = new NotificationRequestDTO();
                request.setRecipientId(follower.getUserId());
                request.setActorId(event.getAuthorId());
                request.setType(NotificationType.NEW_POST);
                request.setTitle("New post from an author you follow");
                String authorName = event.getAuthorName() == null || event.getAuthorName().isBlank()
                        ? "An author you follow"
                        : event.getAuthorName();
                request.setMessage(authorName + " published \"" + event.getTitle() + "\".");
                request.setRelatedId(event.getPostId());
                request.setRelatedType("POST");
                request.setEmailTo(follower.getEmail());
                request.setEmailSubject("New post on InkWell");
                request.setEmailMessage(authorName + " published \"" + event.getTitle() + "\" on InkWell.");
                
                notificationService.send(request);
            }
        } catch (Exception exception) {
            logger.warn("Unable to notify followers for post {}: {}", event.getPostId(), exception.getMessage());
        }
    }
}
