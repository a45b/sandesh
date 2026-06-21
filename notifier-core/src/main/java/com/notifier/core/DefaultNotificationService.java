package com.notifier.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Default implementation of {@link NotificationService}.
 *
 * <p>Validates the incoming {@link NotificationRequest}, generates a UUID,
 * builds and persists a {@link Notification} via {@link NotificationRepository},
 * logs the outcome via SLF4J, and returns a {@link NotificationResult}.
 *
 * <p>This class has no Spring dependencies and can be instantiated with {@code new}.
 */
public class DefaultNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationService.class);

    private static final int MAX_RECIPIENT_LENGTH = 320;
    private static final int MAX_SUBJECT_LENGTH   = 255;
    private static final int MAX_BODY_LENGTH       = 10_000;

    private final NotificationRepository repository;

    /**
     * Constructs a {@code DefaultNotificationService} backed by the given repository.
     *
     * @param repository the persistence abstraction; must not be {@code null}
     */
    public DefaultNotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Validation rules (in order):
     * <ol>
     *   <li>{@code recipient} — must not be null, empty, blank, or longer than 320 chars</li>
     *   <li>{@code subject}   — must not be null, empty, blank, or longer than 255 chars</li>
     *   <li>{@code body}      — must not be null, empty, blank, or longer than 10,000 chars</li>
     *   <li>{@code channel}   — must not be null</li>
     * </ol>
     *
     * @throws InvalidNotificationException     if any field fails validation
     * @throws NotificationPersistenceException if the repository throws during save
     */
    @Override
    public NotificationResult send(NotificationRequest request) {
        final String recipient = request.getRecipient();
        final String subject   = request.getSubject();
        final String body      = request.getBody();
        final NotificationChannel channel = request.getChannel();

        // --- Validate recipient ---
        if (recipient == null || recipient.trim().isEmpty()) {
            throw new InvalidNotificationException(
                    "recipient must not be null or blank");
        }
        if (recipient.length() > MAX_RECIPIENT_LENGTH) {
            throw new InvalidNotificationException(
                    "recipient must not exceed " + MAX_RECIPIENT_LENGTH + " characters");
        }

        // --- Validate subject ---
        if (subject == null || subject.trim().isEmpty()) {
            throw new InvalidNotificationException(
                    "subject must not be null or blank");
        }
        if (subject.length() > MAX_SUBJECT_LENGTH) {
            throw new InvalidNotificationException(
                    "subject must not exceed " + MAX_SUBJECT_LENGTH + " characters");
        }

        // --- Validate body ---
        if (body == null || body.trim().isEmpty()) {
            throw new InvalidNotificationException(
                    "body must not be null or blank");
        }
        if (body.length() > MAX_BODY_LENGTH) {
            throw new InvalidNotificationException(
                    "body must not exceed " + MAX_BODY_LENGTH + " characters");
        }

        // --- Validate channel ---
        if (channel == null) {
            throw new InvalidNotificationException("channel must not be null");
        }

        // --- Build and persist notification ---
        final String notificationId = UUID.randomUUID().toString();
        final Instant now = Instant.now(Clock.systemUTC());

        final Notification notification = Notification.builder()
                .id(notificationId)
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(channel)
                .status(NotificationStatus.SENT)
                .createdAt(now)
                .updatedAt(now)
                .build();

        final Notification saved;
        try {
            saved = repository.save(notification);
        } catch (Exception cause) {
            log.error("Failed to persist notification for recipient={}, channel={}: {}",
                    recipient, channel, cause.getMessage());
            throw new NotificationPersistenceException(
                    "Failed to persist notification for recipient: " + recipient, cause);
        }

        // --- Log success (body is NEVER logged) ---
        log.info("Notification sent: id={}, recipient={}, channel={}",
                saved.getId(), recipient, channel);

        return NotificationResult.builder()
                .notificationId(saved.getId())
                .status(NotificationStatus.SENT)
                .sentAt(saved.getCreatedAt())
                .build();
    }
}
