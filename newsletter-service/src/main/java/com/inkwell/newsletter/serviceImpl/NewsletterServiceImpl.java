package com.inkwell.newsletter.serviceImpl;

import com.inkwell.newsletter.dto.SubscribeRequestDTO;
import com.inkwell.newsletter.dto.SubscriberResponseDTO;
import com.inkwell.newsletter.entity.Subscriber;
import com.inkwell.newsletter.entity.SubscriberStatus;
import com.inkwell.newsletter.repository.SubscriberRepository;
import com.inkwell.newsletter.service.NewsletterService;
import com.inkwell.newsletter.event.PostPublishedEvent;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NewsletterServiceImpl implements NewsletterService {

    private static final int TOKEN_EXPIRY_HOURS = 24;
    private static final Set<String> BLOCKED_RECIPIENT_DOMAINS = Set.of();

    private static final Logger logger = LoggerFactory.getLogger(NewsletterServiceImpl.class);

    private final SubscriberRepository subscriberRepository;
    private final JavaMailSender emailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.mode:auto}")
    private String mailMode;

    @Value("${app.mail.outbox-dir:runtime-outbox/newsletter}")
    private String outboxDir;

    @Value("${app.frontend.base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    @Value("${app.mail.per-message-delay-ms:250}")
    private long perMessageDelayMs;

    @Value("${app.mail.from-name:InkWell}")
    private String mailFromName;

    @Override
    public Subscriber subscribe(SubscribeRequestDTO request) {
        logger.info("Subscription request received for email: {}", request.getEmail());

        Optional<Subscriber> existingSubscriber = subscriberRepository.findByEmail(request.getEmail());

        if (existingSubscriber.isPresent()) {
            Subscriber sub = existingSubscriber.get();
            if (sub.getStatus() == SubscriberStatus.ACTIVE) {
                throw new RuntimeException("Email is already actively subscribed");
            } else if (sub.getStatus() == SubscriberStatus.PENDING) {
                // Resend confirmation
                sendConfirmationEmail(sub.getEmail(), sub.getToken());
                return sub;
            } else if (sub.getStatus() == SubscriberStatus.UNSUBSCRIBED) {
                // Re-subscribe flow
                sub.setStatus(SubscriberStatus.ACTIVE);
                sub.setToken(UUID.randomUUID().toString());
                sub.setTokenExpiresAt(LocalDateTime.now().plusHours(TOKEN_EXPIRY_HOURS));
                sub.setSubscribedAt(LocalDateTime.now());
                sub.setPreferences(request.getPreferences());
                Subscriber saved = subscriberRepository.save(sub);
                sendWelcomeEmail(saved.getEmail());
                return saved;
            }
        }

        // New subscriber
        Subscriber subscriber = Subscriber.builder()
                .email(request.getEmail())
                .fullName(request.getFullName())
                .userId(request.getUserId())
                .status(SubscriberStatus.PENDING) // Set to PENDING as required
                .subscribedAt(LocalDateTime.now())
                .token(UUID.randomUUID().toString())
                .tokenExpiresAt(LocalDateTime.now().plusHours(TOKEN_EXPIRY_HOURS))
                .preferences(request.getPreferences())
                .build();

        Subscriber savedSubscriber = subscriberRepository.save(subscriber);
        
        // Send confirmation email (Double Opt-In)
        sendConfirmationEmail(savedSubscriber.getEmail(), savedSubscriber.getToken());
        
        return savedSubscriber;
    }

    @Override
    public void confirmSubscription(String token) {
        logger.info("Confirming subscription for token: {}", token);

        Subscriber subscriber = subscriberRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid or expired confirmation token"));

        if (subscriber.getTokenExpiresAt() == null || subscriber.getTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Confirmation token has expired. Please subscribe again.");
        }

        if (subscriber.getStatus() == SubscriberStatus.ACTIVE) {
            throw new RuntimeException("Subscription is already active");
        }

        subscriber.setStatus(SubscriberStatus.ACTIVE);
        subscriber.setToken(UUID.randomUUID().toString());
        subscriber.setTokenExpiresAt(LocalDateTime.now().plusHours(TOKEN_EXPIRY_HOURS));
        subscriberRepository.save(subscriber);

        logger.info("Subscription confirmed for email: {}", subscriber.getEmail());
        sendWelcomeEmail(subscriber.getEmail());
    }

    @Override
    public void unsubscribe(String token) {
        logger.info("Unsubscribe request for token: {}", token);

        Subscriber subscriber = subscriberRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid or expired token"));

        subscriber.setStatus(SubscriberStatus.UNSUBSCRIBED);
        subscriber.setUnsubscribedAt(LocalDateTime.now());
        subscriber.setToken(UUID.randomUUID().toString());
        subscriber.setTokenExpiresAt(LocalDateTime.now().plusHours(TOKEN_EXPIRY_HOURS));

        subscriberRepository.save(subscriber);
        logger.info("Successfully unsubscribed: {}", subscriber.getEmail());
    }

    @Override
    public Optional<Subscriber> getSubscriberByEmail(String email) {
        return subscriberRepository.findByEmail(email);
    }

    @Override
    public Subscriber getSubscriberById(Long subscriberId) {
        return subscriberRepository.findById(subscriberId)
                .orElseThrow(() -> new RuntimeException("Subscriber not found"));
    }

    @Override
    public List<Subscriber> getAllSubscribers() {
        return subscriberRepository.findAll();
    }

    @Override
    public void updatePreferences(Long subscriberId, String preferences) {
        Subscriber subscriber = subscriberRepository.findById(subscriberId)
                .orElseThrow(() -> new RuntimeException("Subscriber not found"));
                
        subscriber.setPreferences(preferences);
        subscriberRepository.save(subscriber);
        logger.info("Updated preferences for subscriber ID: {}", subscriberId);
    }

    @Override
    public int getSubscriberCount() {
        return subscriberRepository.countByStatus(SubscriberStatus.ACTIVE);
    }

    // ==================== EMAIL DISPATCH ====================

    private void sendConfirmationEmail(String toEmail, String token) {
        String confirmUrl = buildFrontendUrl("newsletter", "confirm", token);
        String subject = "Action Required: Confirm Your Subscription to InkWell";
        
        // Restoring the link with improved formatting
        String content = "Hello,\n\n" +
                         "Thank you for your interest in InkWell! We're excited to have you join our community of readers.\n\n" +
                         "To ensure we have the right email address, please confirm your subscription by clicking the link below:\n\n" +
                         confirmUrl + "\n\n" +
                         "If the link above doesn't work, please copy and paste it into your browser's address bar.\n\n" +
                         "If you didn't request this subscription, you can safely ignore this email.\n\n" +
                         "Best regards,\nThe InkWell Team";
                         
        sendSimpleEmail(toEmail, subject, content);
    }

    @Override
    public void sendWelcomeEmail(String toEmail) {
        String subject = "Welcome to InkWell! You're Subscribed";
        String content = "Hello,\n\n" +
                         "Success! Your subscription to the InkWell Newsletter is now active.\n\n" +
                         "You'll now receive our latest essays and updates directly in your inbox every Sunday. " +
                         "We're thrilled to have you with us!\n\n" +
                         "If you ever wish to stop receiving these emails, you can find an unsubscribe link at the bottom of every message.\n\n" +
                         "Happy reading,\nThe InkWell Team";
        
        sendSimpleEmail(toEmail, subject, content);
    }

    @Override
    public void sendNewsletter(String subject, String content, List<String> targetTags) {
        logger.info("Starting newsletter campaign: {}", subject);
        
        List<Subscriber> activeSubscribers = getUniqueActiveSubscribers();
        
        // Filter by tags if provided (simple implementation: if subscriber preferences contain any of the target tags)
        if (targetTags != null && !targetTags.isEmpty()) {
            activeSubscribers = activeSubscribers.stream()
                .filter(sub -> {
                    if (sub.getPreferences() == null || sub.getPreferences().isEmpty()) return false;
                    for (String tag : targetTags) {
                        if (sub.getPreferences().toLowerCase().contains(tag.toLowerCase())) {
                            return true;
                        }
                    }
                    return false;
                })
                .collect(Collectors.toList());
        }

        DeliverySummary summary = new DeliverySummary();
        for (Subscriber sub : activeSubscribers) {
            String unsubUrl = buildFrontendUrl("newsletter", "unsubscribe", sub.getToken());
            String personalizedContent = content + "\n\n---\nTo unsubscribe, click here: " + unsubUrl;

            summary.record(sendEmail(sub.getEmail(), subject, personalizedContent, unsubUrl), sub.getEmail());
            pauseBetweenMessages();
        }
        
        logger.info(
                "Newsletter campaign completed. smtpSent={}, outboxQueued={}, skipped={}, failed={}, recipients={}",
                summary.smtpSent,
                summary.outboxQueued,
                summary.skipped,
                summary.failed,
                activeSubscribers.size()
        );
    }

    @Override
    public void sendPostNotification(PostPublishedEvent event) {
        logger.info("Processing post notification for post: {} by author: {}", event.getPostId(), event.getAuthorId());
        
        List<Subscriber> activeSubscribers = getUniqueActiveSubscribers();
        
        String postUrl = buildFrontendUrl("blog", String.valueOf(event.getPostId()));
        String subject = "New Post: " + event.getTitle();
        String content = "Hello,\n\n" + event.getAuthorName() + " has just published a new post: \"" + event.getTitle() + "\".\n\n" +
                         "Read it here: " + postUrl + "\n\n" +
                         "Best regards,\nInkWell Team";
        
        DeliverySummary summary = new DeliverySummary();
        for (Subscriber sub : activeSubscribers) {
            String unsubUrl = buildFrontendUrl("newsletter", "unsubscribe", sub.getToken());
            String personalizedContent = content + "\n\n---\nTo unsubscribe, click here: " + unsubUrl;
            summary.record(sendEmail(sub.getEmail(), subject, personalizedContent, unsubUrl), sub.getEmail());
            pauseBetweenMessages();
        }
        
        logger.info(
                "Post notification completed. smtpSent={}, outboxQueued={}, skipped={}, failed={}, recipients={}",
                summary.smtpSent,
                summary.outboxQueued,
                summary.skipped,
                summary.failed,
                activeSubscribers.size()
        );
    }

    private void sendSimpleEmail(String to, String subject, String text) {
        String normalizedRecipient = normalizeEmail(to);
        if (!isDeliverableRecipient(normalizedRecipient)) {
            logger.warn("Skipping non-deliverable simple email recipient: {}", to);
            return;
        }

        if (shouldUseFileOutbox()) {
            writeEmailToOutbox(normalizedRecipient, subject, text);
            return;
        }

        try {
            MimeMessage message = emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            
            String fromIdentity = String.format("%s <%s>", mailFromName, senderAddress());
            helper.setFrom(fromIdentity);
            helper.setReplyTo(senderAddress());
            helper.setTo(normalizedRecipient);
            helper.setSubject(subject);
            helper.setText(text, false);

            emailSender.send(message);
            logger.info("Simple email successfully sent to: {} (From: {})", normalizedRecipient, fromIdentity);
        } catch (Exception e) {
            logger.error("Failed to send simple email to {}: {}", normalizedRecipient, e.getMessage());
            if (!"smtp".equalsIgnoreCase(mailMode)) {
                writeEmailToOutbox(normalizedRecipient, subject, text);
            }
        }
    }

    private DeliveryResult sendEmail(String to, String subject, String text) {
        return sendEmail(to, subject, text, null);
    }

    private DeliveryResult sendEmail(String to, String subject, String text, String unsubscribeUrl) {
        String normalizedRecipient = normalizeEmail(to);
        if (!isDeliverableRecipient(normalizedRecipient)) {
            logger.warn("Skipping non-deliverable newsletter recipient: {}", to);
            return DeliveryResult.SKIPPED;
        }

        if (shouldUseFileOutbox()) {
            return writeEmailToOutbox(normalizedRecipient, subject, text) ? DeliveryResult.OUTBOX : DeliveryResult.FAILED;
        }

        try {
            MimeMessage message = emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            
            String fromIdentity = String.format("%s <%s>", mailFromName, senderAddress());
            helper.setFrom(fromIdentity);
            helper.setReplyTo(senderAddress());
            helper.setTo(normalizedRecipient);
            helper.setSubject(subject);
            helper.setText(text, false);
            
            if (unsubscribeUrl != null && !unsubscribeUrl.isBlank()) {
                message.setHeader("List-Unsubscribe", "<" + unsubscribeUrl + ">");
                message.setHeader("List-Unsubscribe-Post", "List-Unsubscribe=One-Click");
            }

            emailSender.send(message);
            logger.info("Email successfully sent to: {} (From: {})", normalizedRecipient, fromIdentity);
            return DeliveryResult.SMTP;
        } catch (Exception e) {
            logger.error("Failed to send email to {}: {}", normalizedRecipient, e.getMessage());
            if (!"smtp".equalsIgnoreCase(mailMode)) {
                return writeEmailToOutbox(normalizedRecipient, subject, text) ? DeliveryResult.OUTBOX : DeliveryResult.FAILED;
            }
            return DeliveryResult.FAILED;
        }
    }

    private boolean shouldUseFileOutbox() {
        if ("file".equalsIgnoreCase(mailMode)) {
            return true;
        }
        if ("smtp".equalsIgnoreCase(mailMode)) {
            return false;
        }
        return isPlaceholderMailConfig(mailUsername) || isPlaceholderMailConfig(mailPassword);
    }

    private boolean isPlaceholderMailConfig(String value) {
        return value == null
                || value.isBlank()
                || value.contains("your-email")
                || value.contains("your-app-password");
    }

    private String buildFrontendUrl(String... pathSegments) {
        return UriComponentsBuilder.fromUriString(normalizedFrontendBaseUrl())
                .pathSegment(pathSegments)
                .toUriString();
    }

    private String normalizedFrontendBaseUrl() {
        if (frontendBaseUrl == null || frontendBaseUrl.isBlank()) {
            return "http://localhost:5173";
        }
        return frontendBaseUrl.replaceAll("/+$", "");
    }

    private List<Subscriber> getUniqueActiveSubscribers() {
        Map<String, Subscriber> subscribersByEmail = new LinkedHashMap<>();
        List<Subscriber> allSubscribers = subscriberRepository.findAll();
        
        long activeCount = 0;
        long pendingCount = 0;
        
        for (Subscriber subscriber : allSubscribers) {
            if (subscriber.getStatus() == SubscriberStatus.ACTIVE) {
                activeCount++;
                String email = normalizeEmail(subscriber.getEmail());
                if (email == null) {
                    logger.warn("Skipping active subscriber {} because email is blank", subscriber.getSubscriberId());
                    continue;
                }
                subscribersByEmail.putIfAbsent(email, subscriber);
            } else if (subscriber.getStatus() == SubscriberStatus.PENDING) {
                pendingCount++;
            }
        }
        
        logger.info("Found {} unique active subscribers (total active: {}, total pending: {})", 
                subscribersByEmail.size(), activeCount, pendingCount);
        return List.copyOf(subscribersByEmail.values());
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase();
    }

    private boolean isDeliverableRecipient(String email) {
        if (email == null) {
            return false;
        }
        try {
            InternetAddress address = new InternetAddress(email);
            address.validate();
            int atIndex = email.lastIndexOf('@');
            if (atIndex < 0 || atIndex == email.length() - 1) {
                return false;
            }
            String domain = email.substring(atIndex + 1);
            return !BLOCKED_RECIPIENT_DOMAINS.contains(domain);
        } catch (Exception exception) {
            return false;
        }
    }

    private String senderAddress() {
        return (mailUsername != null && !mailUsername.isBlank()) ? mailUsername : "noreply@inkwell.com";
    }

    private void pauseBetweenMessages() {
        if (perMessageDelayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(perMessageDelayMs);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean writeEmailToOutbox(String to, String subject, String text) {
        try {
            Path directory = Path.of(outboxDir);
            Files.createDirectories(directory);
            String filename = LocalDateTime.now().toString().replace(":", "-")
                    + "-"
                    + UUID.randomUUID()
                    + ".txt";
            String body = "TO: " + to + System.lineSeparator()
                    + "SUBJECT: " + subject + System.lineSeparator()
                    + System.lineSeparator()
                    + text
                    + System.lineSeparator();
            Files.writeString(directory.resolve(filename), body, StandardCharsets.UTF_8);
            logger.info("Email written to local outbox for {}", to);
            return true;
        } catch (IOException ioException) {
            logger.error("Failed to write email to local outbox for {}: {}", to, ioException.getMessage());
            return false;
        }
    }

    private enum DeliveryResult {
        SMTP,
        OUTBOX,
        SKIPPED,
        FAILED
    }

    private static class DeliverySummary {
        private int smtpSent;
        private int outboxQueued;
        private int skipped;
        private int failed;

        private void record(DeliveryResult result, String email) {
            switch (result) {
                case SMTP -> smtpSent++;
                case OUTBOX -> outboxQueued++;
                case SKIPPED -> skipped++;
                case FAILED -> {
                    failed++;
                    logger.error("Email delivery failed for {}", email);
                }
            }
        }
    }

    @Override
    public SubscriberResponseDTO convertToResponseDTO(Subscriber sub) {
        return new SubscriberResponseDTO(
            sub.getSubscriberId(),
            sub.getEmail(),
            sub.getUserId(),
            sub.getFullName(),
            sub.getStatus(),
            sub.getSubscribedAt(),
            sub.getPreferences()
        );
    }
}
