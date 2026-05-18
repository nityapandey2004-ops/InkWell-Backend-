package com.inkwell.notification.serviceImpl;

import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.NotificationResponseDTO;
import com.inkwell.notification.entity.Notification;
import com.inkwell.notification.entity.NotificationType;
import com.inkwell.notification.exception.ResourceNotFoundException;
import com.inkwell.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import jakarta.mail.internet.MimeMessage;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private JavaMailSender emailSender;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private Notification notification;
    private NotificationRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        // Set @Value fields
        ReflectionTestUtils.setField(notificationService, "mailUsername", "test@inkwell.com");
        ReflectionTestUtils.setField(notificationService, "mailPassword", "password");
        ReflectionTestUtils.setField(notificationService, "mailMode", "smtp");
        ReflectionTestUtils.setField(notificationService, "outboxDir", "target/test-outbox");

        lenient().when(emailSender.createMimeMessage()).thenReturn(mimeMessage);

        notification = Notification.builder()
                .notificationId(1L)
                .recipientId(1L)
                .actorId(2L)
                .type(NotificationType.NEW_COMMENT)
                .title("Test")
                .message("Message")
                .isRead(false)
                .build();

        requestDTO = new NotificationRequestDTO();
        requestDTO.setRecipientId(1L);
        requestDTO.setActorId(2L);
        requestDTO.setType(NotificationType.NEW_COMMENT);
        requestDTO.setTitle("Test");
        requestDTO.setMessage("Message");
    }

    @Test
    void send_WithoutEmail_ShouldSaveAndReturn() {
        when(notificationRepository.save(any())).thenReturn(notification);

        NotificationResponseDTO result = notificationService.send(requestDTO);

        assertNotNull(result);
        assertEquals(1L, result.getNotificationId());
        verify(notificationRepository).save(any());
        verify(emailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void send_WithEmail_ShouldSaveAndSendEmail() {
        requestDTO.setEmailTo("test@example.com");
        when(notificationRepository.save(any())).thenReturn(notification);

        NotificationResponseDTO result = notificationService.send(requestDTO);

        assertNotNull(result);
        verify(emailSender).send(any(MimeMessage.class));
    }

    @Test
    void sendBulk_ShouldSaveAll() {
        notificationService.sendBulk(Arrays.asList(1L, 2L), "Title", "Msg", "BROADCAST");

        verify(notificationRepository).saveAll(anyList());
    }

    @Test
    void markAsRead_ShouldUpdateStatus() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        notificationService.markAsRead(1L);

        assertTrue(notification.isRead());
        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsRead_NotFound_ShouldThrowException() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> notificationService.markAsRead(1L));
    }

    @Test
    void getUnreadCount_ShouldReturnCount() {
        when(notificationRepository.countByRecipientIdAndIsRead(1L, false)).thenReturn(5);

        int result = notificationService.getUnreadCount(1L);

        assertEquals(5, result);
    }

    @Test
    void deleteNotification_Exists_ShouldDelete() {
        when(notificationRepository.existsById(1L)).thenReturn(true);

        notificationService.deleteNotification(1L);

        verify(notificationRepository).deleteByNotificationId(1L);
    }

    @Test
    void deleteRead_ShouldDeleteReadOnly() {
        notificationService.deleteRead(1L);

        verify(notificationRepository).deleteByRecipientIdAndIsRead(1L, true);
    }
}
