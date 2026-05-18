package com.inkwell.newsletter.listener;

import com.inkwell.newsletter.dto.NewsletterCampaignDTO;
import com.inkwell.newsletter.event.NewsletterDispatchEvent;
import com.inkwell.newsletter.event.PostPublishedEvent;
import com.inkwell.newsletter.service.NewsletterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NewsletterEventListenerTest {

    @Mock
    private NewsletterService newsletterService;

    @InjectMocks
    private NewsletterEventListener listener;

    @Test
    void handlePostPublished_ShouldDelegateToService() {
        PostPublishedEvent event = new PostPublishedEvent(10L, 99L, "Author", "Fresh post");

        listener.handlePostPublished(event);

        verify(newsletterService).sendPostNotification(event);
    }

    @Test
    void handlePostPublished_ShouldSwallowServiceFailure() {
        PostPublishedEvent event = new PostPublishedEvent(10L, 99L, "Author", "Fresh post");
        doThrow(new RuntimeException("boom")).when(newsletterService).sendPostNotification(event);

        assertDoesNotThrow(() -> listener.handlePostPublished(event));
    }

    @Test
    void handleNewsletterDispatch_ShouldDelegateToService() {
        NewsletterCampaignDTO request = new NewsletterCampaignDTO();
        request.setSubject("Weekly");
        request.setContent("News");
        request.setTargetTags(List.of("java"));

        listener.handleNewsletterDispatch(new NewsletterDispatchEvent(request));

        verify(newsletterService).sendNewsletter("Weekly", "News", List.of("java"));
    }

    @Test
    void handleNewsletterDispatch_ShouldSwallowServiceFailure() {
        NewsletterCampaignDTO request = new NewsletterCampaignDTO();
        request.setSubject("Weekly");
        request.setContent("News");
        request.setTargetTags(List.of("java"));
        doThrow(new RuntimeException("boom")).when(newsletterService).sendNewsletter("Weekly", "News", List.of("java"));

        assertDoesNotThrow(() -> listener.handleNewsletterDispatch(new NewsletterDispatchEvent(request)));
    }
}
