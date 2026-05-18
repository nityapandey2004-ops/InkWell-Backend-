package com.inkwell.newsletter.service;

import com.inkwell.newsletter.dto.SubscribeRequestDTO;
import com.inkwell.newsletter.dto.SubscriberResponseDTO;
import com.inkwell.newsletter.entity.Subscriber;
import com.inkwell.newsletter.event.PostPublishedEvent;
import java.util.List;
import java.util.Optional;

public interface NewsletterService {
    
    // Core Subscription Lifecycle
    Subscriber subscribe(SubscribeRequestDTO request);
    void confirmSubscription(String token);
    void unsubscribe(String token);
    
    // Subscriber Management
    Optional<Subscriber> getSubscriberByEmail(String email);
    Subscriber getSubscriberById(Long subscriberId);
    List<Subscriber> getAllSubscribers();
    void updatePreferences(Long subscriberId, String preferences);
    int getSubscriberCount();
    
    // Email Dispatch
    void sendWelcomeEmail(String email);
    void sendNewsletter(String subject, String content, List<String> targetTags);
    void sendPostNotification(PostPublishedEvent event);
    
    // Helper
    SubscriberResponseDTO convertToResponseDTO(Subscriber subscriber);
}
