package com.inkwell.newsletter.serviceImpl;

import com.inkwell.newsletter.dto.SubscribeRequestDTO;
import com.inkwell.newsletter.entity.Subscriber;
import com.inkwell.newsletter.entity.SubscriberStatus;
import com.inkwell.newsletter.repository.SubscriberRepository;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterServiceImplTest {

    @Mock
    private SubscriberRepository subscriberRepository;

    @Mock
    private JavaMailSender emailSender;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private NewsletterServiceImpl newsletterService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(newsletterService, "mailUsername", "test@inkwell.com");
        ReflectionTestUtils.setField(newsletterService, "mailMode", "smtp");
        ReflectionTestUtils.setField(newsletterService, "mailFromName", "InkWell");
        
        when(emailSender.createMimeMessage()).thenReturn(mimeMessage);
    }

    @Test
    void subscribe_NewSubscriber_ShouldSaveAndSendConfirmation() {
        SubscribeRequestDTO request = new SubscribeRequestDTO();
        request.setEmail("new@example.com");
        request.setFullName("New User");

        when(subscriberRepository.findByEmail(any())).thenReturn(Optional.empty());
        when(subscriberRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Subscriber result = newsletterService.subscribe(request);

        assertNotNull(result);
        assertEquals(SubscriberStatus.PENDING, result.getStatus());
        verify(subscriberRepository).save(any());
        verify(emailSender).send(any(MimeMessage.class));
    }

    @Test
    void confirmSubscription_ValidToken_ShouldActivate() {
        String token = "valid-token";
        Subscriber subscriber = Subscriber.builder()
                .email("test@example.com")
                .status(SubscriberStatus.PENDING)
                .token(token)
                .tokenExpiresAt(LocalDateTime.now().plusHours(1))
                .build();

        when(subscriberRepository.findByToken(token)).thenReturn(Optional.of(subscriber));

        newsletterService.confirmSubscription(token);

        assertEquals(SubscriberStatus.ACTIVE, subscriber.getStatus());
        verify(subscriberRepository).save(subscriber);
        verify(emailSender).send(any(MimeMessage.class)); // Welcome email
    }

    @Test
    void unsubscribe_ValidToken_ShouldDeactivate() {
        String token = "unsub-token";
        Subscriber subscriber = Subscriber.builder()
                .email("test@example.com")
                .status(SubscriberStatus.ACTIVE)
                .token(token)
                .build();

        when(subscriberRepository.findByToken(token)).thenReturn(Optional.of(subscriber));

        newsletterService.unsubscribe(token);

        assertEquals(SubscriberStatus.UNSUBSCRIBED, subscriber.getStatus());
        assertNotNull(subscriber.getUnsubscribedAt());
        verify(subscriberRepository).save(subscriber);
    }

    @Test
    void subscribe_AlreadyActive_ShouldThrowException() {
        SubscribeRequestDTO request = new SubscribeRequestDTO();
        request.setEmail("active@example.com");

        Subscriber activeSub = Subscriber.builder()
                .status(SubscriberStatus.ACTIVE)
                .build();

        when(subscriberRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(activeSub));

        assertThrows(RuntimeException.class, () -> newsletterService.subscribe(request));
    }
}
