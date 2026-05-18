package com.inkwell.notification.controller;

import com.inkwell.notification.client.AuditClient;
import com.inkwell.notification.dto.AuditLogRequestDTO;
import com.inkwell.notification.dto.BulkNotificationRequestDTO;
import com.inkwell.notification.dto.MessageResponseDTO;
import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.NotificationResponseDTO;
import com.inkwell.notification.security.JwtUtil;
import com.inkwell.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private static final Logger logger = LoggerFactory.getLogger(NotificationController.class);

    private final NotificationService notificationService;
    private final JwtUtil jwtUtil;
    private final AuditClient auditClient;

    @org.springframework.beans.factory.annotation.Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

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

    private boolean hasInternalAccess(String serviceToken) {
        return serviceToken != null && serviceToken.equals(internalServiceToken);
    }

    private boolean isAdmin(String authHeader) {
        return "ADMIN".equals(getRole(authHeader));
    }

    private boolean canAccessUser(Long targetUserId, String authHeader) {
        Long requesterId = getUserId(authHeader);
        return requesterId != null && (requesterId.equals(targetUserId) || isAdmin(authHeader));
    }

    // POST /api/notifications
    @PostMapping
    public ResponseEntity<?> sendNotification(@Valid @RequestBody NotificationRequestDTO request,
                                              @RequestHeader(value = "Authorization", required = false) String authHeader,
                                              @RequestHeader(value = "X-Service-Token", required = false) String serviceToken) {
        if (!hasInternalAccess(serviceToken) && !isAdmin(authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only internal services or admins can send notifications", false));
        }
        NotificationResponseDTO response = notificationService.send(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponseDTO("Notification sent successfully", true, response));
    }

    // POST /api/notifications/bulk
    @PostMapping("/bulk")
    public ResponseEntity<?> sendBulk(@Valid @RequestBody BulkNotificationRequestDTO request, 
                                     @RequestParam(defaultValue = "BROADCAST") String type,
                                     @RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(getRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can send bulk notifications", false));
        }
        Long actorId = getUserId(authHeader);
        logger.info("AUDIT bulk_notification recipientCount={} type={}", request.getRecipientIds().size(), type);
        notificationService.sendBulk(request.getRecipientIds(), request.getTitle(), request.getMessage(), type);
        if (actorId != null) {
            auditClient.createAuditLog(new AuditLogRequestDTO(
                    actorId,
                    null,
                    "ADMIN",
                    "BULK_NOTIFICATION",
                    "NOTIFICATION",
                    type,
                    "Sent bulk notification to " + request.getRecipientIds().size() + " recipients",
                    "notification-service"
            ));
        }
        return ResponseEntity.ok(new MessageResponseDTO("Bulk notifications dispatched", true));
    }

    // GET /api/notifications/user/{userId}
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getByRecipient(@PathVariable Long userId,
                                            @RequestHeader("Authorization") String authHeader) {
        if (!canAccessUser(userId, authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot view these notifications", false));
        }
        List<NotificationResponseDTO> notifications = notificationService.getByRecipient(userId);
        return ResponseEntity.ok(notifications);
    }

    // GET /api/notifications/user/{userId}/unread-count
    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<?> getUnreadCount(@PathVariable Long userId,
                                            @RequestHeader("Authorization") String authHeader) {
        if (!canAccessUser(userId, authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot view this unread count", false));
        }
        int count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(new MessageResponseDTO("Unread count retrieved", true, count));
    }

    // PUT /api/notifications/{id}/read
    @PutMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(@PathVariable Long id,
                                        @RequestHeader("Authorization") String authHeader) {
        NotificationResponseDTO notification = notificationService.getById(id);
        if (!canAccessUser(notification.getRecipientId(), authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot modify this notification", false));
        }
        notificationService.markAsRead(id);
        return ResponseEntity.ok(new MessageResponseDTO("Notification marked as read", true));
    }

    // PUT /api/notifications/user/{userId}/read-all
    @PutMapping("/user/{userId}/read-all")
    public ResponseEntity<?> markAllRead(@PathVariable Long userId,
                                         @RequestHeader("Authorization") String authHeader) {
        if (!canAccessUser(userId, authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot modify these notifications", false));
        }
        notificationService.markAllRead(userId);
        return ResponseEntity.ok(new MessageResponseDTO("All notifications marked as read", true));
    }

    // DELETE /api/notifications/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteNotification(@PathVariable Long id,
                                                @RequestHeader("Authorization") String authHeader) {
        NotificationResponseDTO notification = notificationService.getById(id);
        if (!canAccessUser(notification.getRecipientId(), authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot delete this notification", false));
        }
        notificationService.deleteNotification(id);
        return ResponseEntity.ok(new MessageResponseDTO("Notification deleted", true));
    }

    // DELETE /api/notifications/user/{userId}/read
    @DeleteMapping("/user/{userId}/read")
    public ResponseEntity<?> deleteRead(@PathVariable Long userId,
                                        @RequestHeader("Authorization") String authHeader) {
        if (!canAccessUser(userId, authHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot delete these notifications", false));
        }
        notificationService.deleteRead(userId);
        return ResponseEntity.ok(new MessageResponseDTO("Read notifications deleted", true));
    }

    // GET /api/notifications
    @GetMapping
    public ResponseEntity<?> getAll(@RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(getRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can view all notifications", false));
        }
        List<NotificationResponseDTO> notifications = notificationService.getAll();
        return ResponseEntity.ok(notifications);
    }

    // POST /api/notifications/test-email
    @PostMapping("/test-email")
    public ResponseEntity<?> sendTestEmail(@RequestHeader("Authorization") String authHeader,
                                           @RequestBody Map<String, String> request) {
        if (!"ADMIN".equals(getRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can send test emails", false));
        }
        notificationService.sendEmail(request.get("toEmail"), request.get("subject"), request.get("content"));
        return ResponseEntity.ok(new MessageResponseDTO("Test email dispatched", true));
    }
}
