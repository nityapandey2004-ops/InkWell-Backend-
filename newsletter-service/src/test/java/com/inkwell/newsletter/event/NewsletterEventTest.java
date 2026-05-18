package com.inkwell.newsletter.event;

import com.inkwell.newsletter.dto.NewsletterCampaignDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NewsletterEventTest {

    @Test
    void postPublishedEvent_ShouldExposeGeneratedMethods() {
        PostPublishedEvent event = new PostPublishedEvent();
        event.setPostId(1L);
        event.setAuthorId(2L);
        event.setAuthorName("Author");
        event.setTitle("Published");

        PostPublishedEvent same = new PostPublishedEvent(1L, 2L, "Author", "Published");

        assertEquals(same, event);
        assertEquals(same.hashCode(), event.hashCode());
        assertEquals(1L, event.getPostId());
        assertEquals(2L, event.getAuthorId());
        assertEquals("Author", event.getAuthorName());
        assertEquals("Published", event.getTitle());
        assertTrue(event.toString().contains("Published"));
    }

    @Test
    void newsletterDispatchEvent_ShouldExposeRequest() {
        NewsletterCampaignDTO request = new NewsletterCampaignDTO();
        request.setSubject("Weekly");
        request.setContent("News");
        request.setTargetTags(List.of("java"));

        NewsletterDispatchEvent event = new NewsletterDispatchEvent();
        event.setRequest(request);

        NewsletterDispatchEvent same = new NewsletterDispatchEvent(request);

        assertEquals(same, event);
        assertEquals(same.hashCode(), event.hashCode());
        assertEquals(request, event.getRequest());
        assertTrue(event.toString().contains("Weekly"));
    }
}
