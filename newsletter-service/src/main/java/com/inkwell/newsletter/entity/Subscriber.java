package com.inkwell.newsletter.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "subscribers",
        indexes = {
                @Index(name = "idx_subscriber_status", columnList = "status"),
                @Index(name = "idx_subscriber_user", columnList = "user_id"),
                @Index(name = "idx_subscriber_token_expiry", columnList = "token_expires_at")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subscriber {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long subscriberId;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "user_id")
    private Long userId; // Nullable for non-registered users

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriberStatus status;

    @Column(name = "subscribed_at", nullable = false, updatable = false)
    private LocalDateTime subscribedAt;

    @Column(name = "unsubscribed_at")
    private LocalDateTime unsubscribedAt;

    @Column(nullable = false, unique = true)
    private String token; // Unique token for confirmation / unsubscribe links

    @Column(name = "token_expires_at")
    private LocalDateTime tokenExpiresAt;

    @Column(columnDefinition = "TEXT")
    private String preferences; // E.g., JSON string or comma-separated tags

    @PrePersist
    void onCreate() {
        if (subscribedAt == null) {
            subscribedAt = LocalDateTime.now();
        }
    }
}
