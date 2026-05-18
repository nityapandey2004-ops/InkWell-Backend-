package com.inkwell.newsletter.dto;

import com.inkwell.newsletter.entity.SubscriberStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriberResponseDTO {
    private Long subscriberId;
    private String email;
    private Long userId;
    private String fullName;
    private SubscriberStatus status;
    private LocalDateTime subscribedAt;
    private String preferences;
}
