package com.inkwell.newsletter.listener;

import com.inkwell.newsletter.config.RabbitMQConfig;
import com.inkwell.newsletter.dto.NewsletterCampaignDTO;
import com.inkwell.newsletter.event.NewsletterDispatchEvent;
import com.inkwell.newsletter.event.PostPublishedEvent;
import com.inkwell.newsletter.service.NewsletterService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NewsletterEventListener {

    private static final Logger logger = LoggerFactory.getLogger(NewsletterEventListener.class);

    private final NewsletterService newsletterService;

    @RabbitListener(queues = RabbitMQConfig.NEWSLETTER_POST_QUEUE)
    public void handlePostPublished(PostPublishedEvent event) {
        logger.info("Received PostPublishedEvent for post: {}", event.getPostId());
        try {
            newsletterService.sendPostNotification(event);
        } catch (Exception e) {
            logger.error("Failed to process new post notification: {}", e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.NEWSLETTER_DISPATCH_QUEUE)
    public void handleNewsletterDispatch(NewsletterDispatchEvent event) {
        NewsletterCampaignDTO request = event.getRequest();
        logger.info("Received NewsletterDispatchEvent for campaign: {}", request.getSubject());
        try {
            newsletterService.sendNewsletter(request.getSubject(), request.getContent(), request.getTargetTags());
        } catch (Exception e) {
            logger.error("Failed to process newsletter dispatch: {}", e.getMessage());
        }
    }
}
