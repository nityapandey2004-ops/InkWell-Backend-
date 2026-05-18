package com.inkwell.notification.listener;

import com.inkwell.notification.client.AuthClient;
import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.UserSummaryDTO;
import com.inkwell.notification.entity.NotificationType;
import com.inkwell.notification.event.PostPublishedEvent;
import com.inkwell.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private NotificationEventListener listener;

    @Test
    void handleCommentNotification_ShouldDelegateToService() {
        NotificationRequestDTO request = new NotificationRequestDTO();
        request.setRecipientId(7L);

        listener.handleCommentNotification(request);

        verify(notificationService).send(request);
    }

    @Test
    void handleCommentNotification_ShouldSwallowServiceFailure() {
        NotificationRequestDTO request = new NotificationRequestDTO();
        request.setRecipientId(7L);
        when(notificationService.send(request)).thenThrow(new RuntimeException("boom"));

        assertDoesNotThrow(() -> listener.handleCommentNotification(request));
    }

    @Test
    void handlePostPublished_ShouldNotifyFollowers() {
        ReflectionTestUtils.setField(listener, "internalServiceToken", "service-token");
        when(authClient.getFollowersByAuthor("service-token", 99L)).thenReturn(List.of(
                new UserSummaryDTO(1L, "reader", "reader@example.com", "Reader", null),
                new UserSummaryDTO(2L, "writer", "writer@example.com", "Writer", null)
        ));

        listener.handlePostPublished(new PostPublishedEvent(10L, 99L, "Fresh post"));

        ArgumentCaptor<NotificationRequestDTO> captor = ArgumentCaptor.forClass(NotificationRequestDTO.class);
        verify(notificationService, times(2)).send(captor.capture());
        NotificationRequestDTO first = captor.getAllValues().get(0);
        assertEquals(1L, first.getRecipientId());
        assertEquals(99L, first.getActorId());
        assertEquals(NotificationType.NEW_POST, first.getType());
        assertEquals(10L, first.getRelatedId());
        assertEquals("POST", first.getRelatedType());
        assertEquals("reader@example.com", first.getEmailTo());
        assertTrue(first.getMessage().contains("Fresh post"));
    }

    @Test
    void handlePostPublished_ShouldSwallowClientFailure() {
        ReflectionTestUtils.setField(listener, "internalServiceToken", "service-token");
        when(authClient.getFollowersByAuthor("service-token", 99L)).thenThrow(new RuntimeException("down"));

        assertDoesNotThrow(() -> listener.handlePostPublished(new PostPublishedEvent(10L, 99L, "Fresh post")));
        verify(notificationService, never()).send(any());
    }
}
