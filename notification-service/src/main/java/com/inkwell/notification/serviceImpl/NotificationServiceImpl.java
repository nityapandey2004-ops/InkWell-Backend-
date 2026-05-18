package com.inkwell.notification.serviceImpl;

import com.inkwell.notification.dto.NotificationRequestDTO;
import com.inkwell.notification.dto.NotificationResponseDTO;
import com.inkwell.notification.entity.Notification;
import com.inkwell.notification.entity.NotificationType;
import com.inkwell.notification.exception.ResourceNotFoundException;
import com.inkwell.notification.mapper.NotificationMapper;
import com.inkwell.notification.repository.NotificationRepository;
import com.inkwell.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final NotificationRepository notificationRepository;
    private final JavaMailSender emailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.mode:auto}")
    private String mailMode;

    @Value("${app.mail.outbox-dir:runtime-outbox/notification}")
    private String outboxDir;

    @Override
    public NotificationResponseDTO send(NotificationRequestDTO requestDTO) {
        logger.info("Sending notification to user: {}", requestDTO.getRecipientId());

        Notification notification = NotificationMapper.toEntity(requestDTO);
        notification.setCreatedAt(LocalDateTime.now());

        Notification saved = notificationRepository.save(notification);
        if (requestDTO.getEmailTo() != null && !requestDTO.getEmailTo().isBlank()) {
            String subject = requestDTO.getEmailSubject() == null || requestDTO.getEmailSubject().isBlank()
                    ? requestDTO.getTitle()
                    : requestDTO.getEmailSubject();
            String content = requestDTO.getEmailMessage() == null || requestDTO.getEmailMessage().isBlank()
                    ? requestDTO.getMessage()
                    : requestDTO.getEmailMessage();
            sendEmail(requestDTO.getEmailTo(), subject, content);
        }
        return NotificationMapper.toResponseDTO(saved);
    }

    @Override
    public void sendBulk(List<Long> recipientIds, String title, String message, String type) {
        logger.info("Sending bulk notification to {} users", recipientIds.size());

        NotificationType notificationType = NotificationType.BROADCAST;
        try {
            notificationType = NotificationType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            notificationType = NotificationType.BROADCAST; // Default to broadcast if invalid
        }

        LocalDateTime now = LocalDateTime.now();
        final NotificationType finalNotificationType = notificationType;

        List<Notification> notifications = recipientIds.stream().map(recipientId -> Notification.builder()
                .recipientId(recipientId)
                .actorId(0L) // System actor
                .type(finalNotificationType)
                .title(title)
                .message(message)
                .isRead(false)
                .createdAt(now)
                .build()).collect(Collectors.toList());

        notificationRepository.saveAll(notifications);
        logger.info("Bulk notifications persisted successfully");
    }

    @Override
    public void sendEmail(String toEmail, String subject, String content) {
        if (shouldUseFileOutbox()) {
            writeEmailToOutbox(toEmail, subject, content);
            return;
        }

        try {
            MimeMessage message = emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());

            String fromAddress = (mailUsername != null && !mailUsername.isBlank()) ? mailUsername : "noreply@inkwell.com";
            String fromIdentity = String.format("InkWell <%s>", fromAddress);
            
            helper.setFrom(fromIdentity);
            helper.setReplyTo(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(content, false);

            emailSender.send(message);
            logger.info("Notification email successfully sent to: {} (From: {})", toEmail, fromIdentity);
        } catch (Exception e) {
            logger.error("Failed to send email to {}: {}", toEmail, e.getMessage());
            if (!"smtp".equalsIgnoreCase(mailMode)) {
                writeEmailToOutbox(toEmail, subject, content);
            }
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

    private void writeEmailToOutbox(String to, String subject, String text) {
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
            logger.info("Email notification written to local outbox for {}", to);
        } catch (IOException ioException) {
            logger.error("Failed to write notification email to local outbox for {}: {}", to, ioException.getMessage());
        }
    }

    @Override
    public List<NotificationResponseDTO> getByRecipient(Long recipientId) {
        List<Notification> notifications = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(recipientId);
        return notifications.stream()
                .map(NotificationMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public NotificationResponseDTO getById(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));
        return NotificationMapper.toResponseDTO(notification);
    }

    @Override
    public int getUnreadCount(Long recipientId) {
        return notificationRepository.countByRecipientIdAndIsRead(recipientId, false);
    }

    @Override
    public List<NotificationResponseDTO> getAll() {
        return notificationRepository.findAll().stream()
                .map(NotificationMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));

        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }
    }

    @Override
    public void markAllRead(Long recipientId) {
        logger.info("Marking all notifications read for user: {}", recipientId);
        notificationRepository.markAllAsReadByRecipientId(recipientId);
    }

    @Override
    public void deleteNotification(Long notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new ResourceNotFoundException("Notification not found with ID: " + notificationId);
        }
        notificationRepository.deleteByNotificationId(notificationId);
    }

    @Override
    public void deleteRead(Long recipientId) {
        logger.info("Deleting all read notifications for user: {}", recipientId);
        notificationRepository.deleteByRecipientIdAndIsRead(recipientId, true);
    }
}
