package com.inkwell.newsletter.event;

import com.inkwell.newsletter.dto.NewsletterCampaignDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NewsletterDispatchEvent {
    private NewsletterCampaignDTO request;
}
