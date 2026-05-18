package com.inkwell.newsletter.controller;

import com.inkwell.newsletter.client.AuditClient;
import com.inkwell.newsletter.client.AuthClient;
import com.inkwell.newsletter.dto.*;
import com.inkwell.newsletter.entity.Subscriber;
import com.inkwell.newsletter.event.NewsletterDispatchEvent;
import com.inkwell.newsletter.security.JwtUtil;
import com.inkwell.newsletter.service.NewsletterService;
import com.inkwell.newsletter.config.RabbitMQConfig;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/newsletter")
@RequiredArgsConstructor
public class NewsletterController {

    private static final Logger logger = LoggerFactory.getLogger(NewsletterController.class);

    private final NewsletterService newsletterService;
    private final JwtUtil jwtUtil;
    private final AuditClient auditClient;
    private final RabbitTemplate rabbitTemplate;
    private final AuthClient authClient;

    @org.springframework.beans.factory.annotation.Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    private String getActorName(Long userId) {
        try {
            UserSummaryDTO user = authClient.getUserById(userId);
            return (user != null && user.getFullName() != null) ? user.getFullName() : (user != null ? user.getUsername() : "Unknown");
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private String getRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractRole(authHeader.substring(7));
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractUserId(authHeader.substring(7));
    }

    private boolean isAdmin(String authHeader) {
        return "ADMIN".equals(getRole(authHeader));
    }

    private boolean hasInternalAccess(String serviceToken) {
        return serviceToken != null && serviceToken.equals(internalServiceToken);
    }

    // POST /api/newsletter/subscribe
    @PostMapping("/subscribe")
    public ResponseEntity<?> subscribe(@Valid @RequestBody SubscribeRequestDTO request) {
        try {
            Subscriber subscriber = newsletterService.subscribe(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new MessageResponseDTO(
                            "Subscription requested successfully. Please check your email to confirm.", true,
                            newsletterService.convertToResponseDTO(subscriber)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // GET /api/newsletter/confirm?token={token}
    @GetMapping("/confirm")
    public ResponseEntity<?> confirmSubscription(@RequestParam String token) {
        try {
            newsletterService.confirmSubscription(token);
            return ResponseEntity.ok(new MessageResponseDTO("Subscription confirmed successfully!", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // GET /api/newsletter/unsubscribe?token={token}
    @GetMapping("/unsubscribe")
    public ResponseEntity<?> unsubscribe(@RequestParam String token) {
        try {
            newsletterService.unsubscribe(token);
            return ResponseEntity.ok(new MessageResponseDTO("Successfully unsubscribed from the newsletter.", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // GET /api/newsletter/status?email={email}
    @GetMapping("/status")
    public ResponseEntity<?> getSubscriptionStatus(@RequestParam String email) {
        var subscriber = newsletterService.getSubscriberByEmail(email);
        boolean isSubscribed = subscriber.isPresent() && "ACTIVE".equalsIgnoreCase(subscriber.get().getStatus().name());
        return ResponseEntity.ok(Map.of(
                "subscribed", isSubscribed,
                "status", subscriber.map(s -> s.getStatus().name()).orElse("NONE")
        ));
    }

    // DELETE /api/newsletter/unsubscribe
    @DeleteMapping("/unsubscribe")
    public ResponseEntity<?> unsubscribeByEmail(@RequestParam String email) {
        try {
            var subscriber = newsletterService.getSubscriberByEmail(email);
            if (subscriber.isPresent()) {
                newsletterService.unsubscribe(subscriber.get().getToken());
                return ResponseEntity.ok(new MessageResponseDTO("Unsubscribed successfully", true));
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new MessageResponseDTO("Subscriber not found", false));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // GET /api/newsletter/subscribers
    @GetMapping("/subscribers")
    public ResponseEntity<?> getAllSubscribers(@RequestHeader("Authorization") String authHeader) {
        try {
            if (!"ADMIN".equals(getRole(authHeader))) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new MessageResponseDTO("Only admins can view subscribers", false));
            }
            List<Subscriber> subscribers = newsletterService.getAllSubscribers();
            List<SubscriberResponseDTO> responses = subscribers.stream()
                    .map(newsletterService::convertToResponseDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(responses);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // POST /api/newsletter/send
    @PostMapping("/send")
    public ResponseEntity<?> sendNewsletter(@RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody NewsletterCampaignDTO request) {
        try {
            if (!"ADMIN".equals(getRole(authHeader))) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new MessageResponseDTO("Only admins can send newsletter campaigns", false));
            }
            Long actorId = getUserId(authHeader);
            logger.info("AUDIT newsletter_campaign_sent subject={}", request.getSubject());

            // Dispatch event to RabbitMQ for async processing
            rabbitTemplate.convertAndSend(RabbitMQConfig.NEWSLETTER_EXCHANGE, "newsletter.dispatch",
                    new NewsletterDispatchEvent(request));

            if (actorId != null) {
                auditClient.createAuditLog(new AuditLogRequestDTO(
                        actorId,
                        getActorName(actorId),
                        "ADMIN",
                        "NEWSLETTER_SEND",
                        "NEWSLETTER",
                        request.getSubject(),
                        "Dispatched newsletter campaign: " + request.getSubject(),
                        "newsletter-service"));
            }
            return ResponseEntity.ok(new MessageResponseDTO("Newsletter campaign queued successfully", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // Removed /posts/{postId}/notify endpoint as it is now handled via RabbitMQ
    // events

    // PUT /api/newsletter/preferences/{subscriberId}
    @PutMapping("/preferences/{subscriberId}")
    public ResponseEntity<?> updatePreferences(@PathVariable Long subscriberId,
            @RequestParam String preferences,
            @RequestHeader("Authorization") String authHeader) {
        try {
            Subscriber subscriber = newsletterService.getSubscriberById(subscriberId);
            Long requesterId = getUserId(authHeader);
            boolean admin = isAdmin(authHeader);
            if (!admin && (requesterId == null || subscriber.getUserId() == null
                    || !subscriber.getUserId().equals(requesterId))) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new MessageResponseDTO("You cannot update these preferences", false));
            }
            newsletterService.updatePreferences(subscriberId, preferences);
            return ResponseEntity.ok(new MessageResponseDTO("Preferences updated successfully", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }

    // GET /api/newsletter/count
    @GetMapping("/count")
    public ResponseEntity<?> getSubscriberCount(@RequestHeader("Authorization") String authHeader) {
        try {
            if (!"ADMIN".equals(getRole(authHeader))) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new MessageResponseDTO("Only admins can view subscriber counts", false));
            }
            int count = newsletterService.getSubscriberCount();
            return ResponseEntity.ok(new MessageResponseDTO("Subscriber count retrieved", true, count));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO(e.getMessage(), false));
        }
    }
}
