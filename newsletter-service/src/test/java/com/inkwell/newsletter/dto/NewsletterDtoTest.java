package com.inkwell.newsletter.dto;

import com.inkwell.newsletter.entity.SubscriberStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NewsletterDtoTest {

    @Test
    void subscribeAndCampaignDtos_ShouldExposeGeneratedMethods() {
        SubscribeRequestDTO subscribe = new SubscribeRequestDTO();
        subscribe.setEmail("reader@example.com");
        subscribe.setFullName("Reader");
        subscribe.setUserId(1L);
        subscribe.setPreferences("java,spring");

        SubscribeRequestDTO sameSubscribe = new SubscribeRequestDTO();
        sameSubscribe.setEmail("reader@example.com");
        sameSubscribe.setFullName("Reader");
        sameSubscribe.setUserId(1L);
        sameSubscribe.setPreferences("java,spring");

        NewsletterCampaignDTO campaign = new NewsletterCampaignDTO();
        campaign.setSubject("Weekly");
        campaign.setContent("News");
        campaign.setTargetTags(List.of("java"));

        assertEquals(sameSubscribe, subscribe);
        assertEquals(sameSubscribe.hashCode(), subscribe.hashCode());
        assertEquals("reader@example.com", subscribe.getEmail());
        assertEquals("Reader", subscribe.getFullName());
        assertEquals(1L, subscribe.getUserId());
        assertEquals("java,spring", subscribe.getPreferences());
        assertEquals("Weekly", campaign.getSubject());
        assertEquals("News", campaign.getContent());
        assertEquals(List.of("java"), campaign.getTargetTags());
        assertTrue(campaign.toString().contains("Weekly"));
    }

    @Test
    void responseAndMessageDtos_ShouldCoverConstructorsAndAccessors() {
        LocalDateTime subscribedAt = LocalDateTime.of(2026, 5, 7, 3, 0);
        SubscriberResponseDTO response = new SubscriberResponseDTO(
                10L, "reader@example.com", 1L, "Reader", SubscriberStatus.ACTIVE,
                subscribedAt, "java");

        SubscriberResponseDTO copy = new SubscriberResponseDTO();
        copy.setSubscriberId(10L);
        copy.setEmail("reader@example.com");
        copy.setUserId(1L);
        copy.setFullName("Reader");
        copy.setStatus(SubscriberStatus.ACTIVE);
        copy.setSubscribedAt(subscribedAt);
        copy.setPreferences("java");

        MessageResponseDTO basic = new MessageResponseDTO("ok", true);
        MessageResponseDTO detailed = new MessageResponseDTO("ok", true, response);

        assertEquals(copy, response);
        assertEquals(copy.hashCode(), response.hashCode());
        assertTrue(response.toString().contains("reader@example.com"));
        assertEquals("ok", basic.getMessage());
        assertTrue(basic.isSuccess());
        assertNull(basic.getData());
        assertEquals(response, detailed.getData());
    }

    @Test
    void auditDto_ShouldExposeFields() {
        AuditLogRequestDTO audit = new AuditLogRequestDTO(
                1L, "Admin", "ADMIN", "SEND", "NEWSLETTER", "1", "details", "newsletter-service");

        assertEquals(1L, audit.getActorId());
        assertEquals("Admin", audit.getActorName());
        assertEquals("ADMIN", audit.getActorRole());
        assertEquals("SEND", audit.getAction());
        assertEquals("NEWSLETTER", audit.getEntityType());
        assertEquals("1", audit.getEntityReference());
        assertEquals("details", audit.getDetails());
        assertEquals("newsletter-service", audit.getSourceService());
    }
}
