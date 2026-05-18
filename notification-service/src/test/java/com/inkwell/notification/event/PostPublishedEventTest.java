package com.inkwell.notification.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PostPublishedEventTest {

    @Test
    void postPublishedEvent_ShouldExposeGeneratedMethods() {
        PostPublishedEvent event = new PostPublishedEvent();
        event.setPostId(1L);
        event.setAuthorId(2L);
        event.setTitle("Published");

        PostPublishedEvent same = new PostPublishedEvent(1L, 2L, "Published");

        assertEquals(same, event);
        assertEquals(same.hashCode(), event.hashCode());
        assertEquals(1L, event.getPostId());
        assertEquals(2L, event.getAuthorId());
        assertEquals("Published", event.getTitle());
        assertTrue(event.toString().contains("Published"));
    }
}
