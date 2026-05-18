package com.inkwell.newsletter.controller;

import com.inkwell.newsletter.client.AuditClient;
import com.inkwell.newsletter.dto.NewsletterCampaignDTO;
import com.inkwell.newsletter.dto.SubscribeRequestDTO;
import com.inkwell.newsletter.dto.SubscriberResponseDTO;
import com.inkwell.newsletter.entity.Subscriber;
import com.inkwell.newsletter.entity.SubscriberStatus;
import com.inkwell.newsletter.security.JwtUtil;
import com.inkwell.newsletter.service.NewsletterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterControllerTest {

    @Mock
    private NewsletterService newsletterService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditClient auditClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private NewsletterController newsletterController;

    @Test
    void subscribe_Success_ShouldReturnCreated() {
        SubscribeRequestDTO request = new SubscribeRequestDTO();
        Subscriber subscriber = new Subscriber();
        when(newsletterService.subscribe(any())).thenReturn(subscriber);
        when(newsletterService.convertToResponseDTO(any())).thenReturn(new SubscriberResponseDTO());

        ResponseEntity<?> response = newsletterController.subscribe(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void confirmSubscription_Success_ShouldReturnOk() {
        doNothing().when(newsletterService).confirmSubscription(anyString());

        ResponseEntity<?> response = newsletterController.confirmSubscription("token");

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void unsubscribe_Success_ShouldReturnOk() {
        doNothing().when(newsletterService).unsubscribe(anyString());

        ResponseEntity<?> response = newsletterController.unsubscribe("token");

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getSubscriptionStatus_Active_ShouldReturnSubscribedTrue() {
        Subscriber subscriber = new Subscriber();
        subscriber.setStatus(SubscriberStatus.ACTIVE);
        when(newsletterService.getSubscriberByEmail("test@example.com")).thenReturn(Optional.of(subscriber));

        ResponseEntity<?> response = newsletterController.getSubscriptionStatus("test@example.com");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals(true, body.get("subscribed"));
        assertEquals("ACTIVE", body.get("status"));
    }

    @Test
    void getAllSubscribers_Admin_ShouldReturnList() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(newsletterService.getAllSubscribers()).thenReturn(Arrays.asList(new Subscriber()));

        ResponseEntity<?> response = newsletterController.getAllSubscribers(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(newsletterService).getAllSubscribers();
    }

    @Test
    void getAllSubscribers_User_ShouldReturnForbidden() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractRole(anyString())).thenReturn("USER");

        ResponseEntity<?> response = newsletterController.getAllSubscribers(authHeader);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void sendNewsletter_Admin_ShouldQueueAndReturnOk() {
        String authHeader = "Bearer token";
        NewsletterCampaignDTO campaign = new NewsletterCampaignDTO();
        campaign.setSubject("Test");
        
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);

        ResponseEntity<?> response = newsletterController.sendNewsletter(authHeader, campaign);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), (Object) any());
        verify(auditClient).createAuditLog(any());
    }

    @Test
    void updatePreferences_Owner_ShouldReturnOk() {
        String authHeader = "Bearer token";
        Subscriber subscriber = new Subscriber();
        subscriber.setUserId(1L);
        
        when(newsletterService.getSubscriberById(1L)).thenReturn(subscriber);
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(jwtUtil.extractRole(anyString())).thenReturn("USER");

        ResponseEntity<?> response = newsletterController.updatePreferences(1L, "new-prefs", authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(newsletterService).updatePreferences(1L, "new-prefs");
    }

    @Test
    void getSubscriberCount_Admin_ShouldReturnCount() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(newsletterService.getSubscriberCount()).thenReturn(10);

        ResponseEntity<?> response = newsletterController.getSubscriberCount(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(newsletterService).getSubscriberCount();
    }
}
