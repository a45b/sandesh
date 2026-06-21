package com.notifier.core;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.AfterTry;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Property-based tests for {@link DefaultNotificationService}.
 *
 * <p>Uses jqwik for property generation and Mockito for repository mocking.
 *
 * <p>Tag format: {@code Feature: notifier-library, Property N: <text>}
 */
class DefaultNotificationServiceProperties {

    // =========================================================================
    // Property 1: Blank-field inputs are always rejected before persistence
    // Validates: Requirements 2.4, 2.5, 2.6
    // =========================================================================

    /**
     * **Validates: Requirements 2.4, 2.5, 2.6**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 1: Blank-field inputs are always rejected before persistence}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 1: Blank-field inputs are always rejected before persistence")
    void property1_blankRecipientIsRejectedBeforePersistence(
            @ForAll("blankStrings") String blankRecipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        DefaultNotificationService svc = new DefaultNotificationService(repo);

        NotificationRequest request = NotificationRequest.builder()
                .recipient(blankRecipient)
                .subject(subject)
                .body(body)
                .channel(channel)
                .build();

        assertThrows(InvalidNotificationException.class, () -> svc.send(request),
                "Expected InvalidNotificationException for blank recipient");
        verifyNoInteractions(repo);
    }

    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 1: Blank-field inputs are always rejected before persistence")
    void property1_blankSubjectIsRejectedBeforePersistence(
            @ForAll("validRecipients") String recipient,
            @ForAll("blankStrings") String blankSubject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        DefaultNotificationService svc = new DefaultNotificationService(repo);

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(blankSubject)
                .body(body)
                .channel(channel)
                .build();

        assertThrows(InvalidNotificationException.class, () -> svc.send(request),
                "Expected InvalidNotificationException for blank subject");
        verifyNoInteractions(repo);
    }

    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 1: Blank-field inputs are always rejected before persistence")
    void property1_blankBodyIsRejectedBeforePersistence(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("blankStrings") String blankBody,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        DefaultNotificationService svc = new DefaultNotificationService(repo);

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(subject)
                .body(blankBody)
                .channel(channel)
                .build();

        assertThrows(InvalidNotificationException.class, () -> svc.send(request),
                "Expected InvalidNotificationException for blank body");
        verifyNoInteractions(repo);
    }

    // =========================================================================
    // Property 2: Valid request always yields a well-formed result
    // Validates: Requirements 2.1, 2.3
    // =========================================================================

    /**
     * **Validates: Requirements 2.1, 2.3**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 2: Valid request always yields a well-formed result}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 2: Valid request always yields a well-formed result")
    void property2_validRequestYieldsWellFormedResult(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(channel)
                .build();

        NotificationResult result = svc.send(request);

        assertNotNull(result.getNotificationId(), "notificationId must not be null");
        assertFalse(result.getNotificationId().isEmpty(), "notificationId must not be empty");
        // Verify it's a valid UUID
        assertDoesNotThrow(() -> UUID.fromString(result.getNotificationId()),
                "notificationId must be a valid UUID");
        assertEquals(NotificationStatus.SENT, result.getStatus(),
                "status must be SENT");
        assertNotNull(result.getSentAt(), "sentAt must not be null");
    }

    // =========================================================================
    // Property 3: Persistence failure always propagates as NotificationPersistenceException
    // Validates: Requirements 2.8, 3.3
    // =========================================================================

    /**
     * **Validates: Requirements 2.8, 3.3**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 3: Persistence failure always propagates as NotificationPersistenceException}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 3: Persistence failure always propagates as NotificationPersistenceException")
    void property3_persistenceFailurePropagatesAsNotificationPersistenceException(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel,
            @ForAll("exceptionMessages") String exceptionMessage) {

        RuntimeException cause = new RuntimeException(exceptionMessage);
        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenThrow(cause);

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(channel)
                .build();

        NotificationPersistenceException thrown = assertThrows(
                NotificationPersistenceException.class,
                () -> svc.send(request),
                "Expected NotificationPersistenceException when repository throws");
        assertEquals(cause, thrown.getCause(),
                "getCause() must equal the injected exception");
    }

    // =========================================================================
    // Property 4: Persisted record is consistent with the request and result
    // Validates: Requirements 3.1, 3.7
    // =========================================================================

    /**
     * **Validates: Requirements 3.1, 3.7**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 4: Persisted record is consistent with the request and result}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 4: Persisted record is consistent with the request and result")
    void property4_persistedRecordIsConsistentWithRequestAndResult(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(channel)
                .build();

        NotificationResult result = svc.send(request);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repo).save(captor.capture());
        Notification persisted = captor.getValue();

        assertEquals(result.getNotificationId(), persisted.getId(),
                "persisted id must equal result notificationId");
        assertEquals(recipient, persisted.getRecipient(), "recipient must match");
        assertEquals(subject, persisted.getSubject(), "subject must match");
        assertEquals(body, persisted.getBody(), "body must match");
        assertEquals(channel, persisted.getChannel(), "channel must match");
        assertEquals(NotificationStatus.SENT, persisted.getStatus(), "status must be SENT");
        assertNotNull(persisted.getCreatedAt(), "createdAt must not be null");
        assertEquals(persisted.getCreatedAt(), persisted.getUpdatedAt(),
                "updatedAt must equal createdAt on creation");
        assertEquals(persisted.getCreatedAt(), result.getSentAt(),
                "result.sentAt must equal persisted createdAt");
    }

    // =========================================================================
    // Property 5: Success path always emits an INFO log containing recipient,
    //             channel, and notificationId
    // Validates: Requirements 4.1
    // =========================================================================

    /**
     * **Validates: Requirements 4.1**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 5: Success path always emits an INFO log containing recipient, channel, and notificationId}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 5: Success path always emits an INFO log containing recipient, channel, and notificationId")
    void property5_successPathEmitsInfoLogWithRequiredFields(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        try (LogCapture capture = LogCapture.forClass(DefaultNotificationService.class)) {
            NotificationRequest request = NotificationRequest.builder()
                    .recipient(recipient)
                    .subject(subject)
                    .body(body)
                    .channel(channel)
                    .build();

            NotificationResult result = svc.send(request);

            List<ILoggingEvent> infoLogs = capture.eventsAtLevel(Level.INFO);
            assertEquals(1, infoLogs.size(),
                    "Exactly one INFO log entry must be emitted on success");

            String logMsg = infoLogs.get(0).getFormattedMessage();
            assertTrue(logMsg.contains(recipient),
                    "INFO log must contain recipient. Log: " + logMsg);
            assertTrue(logMsg.contains(channel.name()),
                    "INFO log must contain channel name. Log: " + logMsg);
            assertTrue(logMsg.contains(result.getNotificationId()),
                    "INFO log must contain notificationId. Log: " + logMsg);
        }
    }

    // =========================================================================
    // Property 6: Failure path always emits an ERROR log containing recipient,
    //             channel, and exception message
    // Validates: Requirements 4.2
    // =========================================================================

    /**
     * **Validates: Requirements 4.2**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 6: Failure path always emits an ERROR log containing recipient, channel, and exception message}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 6: Failure path always emits an ERROR log containing recipient, channel, and exception message")
    void property6_failurePathEmitsErrorLogWithRequiredFields(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel,
            @ForAll("exceptionMessages") String exceptionMessage) {

        RuntimeException cause = new RuntimeException(exceptionMessage);
        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenThrow(cause);

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        try (LogCapture capture = LogCapture.forClass(DefaultNotificationService.class)) {
            NotificationRequest request = NotificationRequest.builder()
                    .recipient(recipient)
                    .subject(subject)
                    .body(body)
                    .channel(channel)
                    .build();

            assertThrows(NotificationPersistenceException.class, () -> svc.send(request));

            List<ILoggingEvent> errorLogs = capture.eventsAtLevel(Level.ERROR);
            assertFalse(errorLogs.isEmpty(),
                    "At least one ERROR log entry must be emitted on failure");

            boolean hasRequiredFields = errorLogs.stream().anyMatch(e -> {
                String msg = e.getFormattedMessage();
                return msg.contains(recipient)
                        && msg.contains(channel.name())
                        && msg.contains(exceptionMessage);
            });
            assertTrue(hasRequiredFields,
                    "ERROR log must contain recipient, channel, and exception message");
        }
    }

    // =========================================================================
    // Property 7: The body field never appears in any log entry
    // Validates: Requirements 4.5
    // =========================================================================

    /**
     * **Validates: Requirements 4.5**
     *
     * <p>Tag: {@code Feature: notifier-library, Property 7: The body field never appears in any log entry}
     *
     * <p>The body generator uses a unique sentinel prefix "BODY_CONTENT:" to ensure
     * the generated body string cannot accidentally match the recipient, channel name,
     * or notification ID in the log output — which would cause a false positive.
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 7: The body field never appears in any log entry")
    void property7_bodyNeverAppearsInLogEntries_successPath(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("uniqueBodies") String body,
            @ForAll NotificationChannel channel) {

        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        try (LogCapture capture = LogCapture.forClass(DefaultNotificationService.class)) {
            NotificationRequest request = NotificationRequest.builder()
                    .recipient(recipient)
                    .subject(subject)
                    .body(body)
                    .channel(channel)
                    .build();

            svc.send(request);

            for (ILoggingEvent event : capture.allEvents()) {
                assertFalse(event.getFormattedMessage().contains(body),
                        "Body must not appear in any log entry. Level=" + event.getLevel()
                                + " Message=" + event.getFormattedMessage());
            }
        }
    }

    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 7: The body field never appears in any log entry")
    void property7_bodyNeverAppearsInLogEntries_failurePath(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("uniqueBodies") String body,
            @ForAll NotificationChannel channel) {

        RuntimeException cause = new RuntimeException("storage error");
        NotificationRepository repo = mock(NotificationRepository.class);
        when(repo.save(any())).thenThrow(cause);

        DefaultNotificationService svc = new DefaultNotificationService(repo);

        try (LogCapture capture = LogCapture.forClass(DefaultNotificationService.class)) {
            NotificationRequest request = NotificationRequest.builder()
                    .recipient(recipient)
                    .subject(subject)
                    .body(body)
                    .channel(channel)
                    .build();

            assertThrows(NotificationPersistenceException.class, () -> svc.send(request));

            for (ILoggingEvent event : capture.allEvents()) {
                assertFalse(event.getFormattedMessage().contains(body),
                        "Body must not appear in any log entry. Level=" + event.getLevel()
                                + " Message=" + event.getFormattedMessage());
            }
        }
    }

    // =========================================================================
    // Arbitraries / generators
    // =========================================================================

    /** Generates null, empty, or whitespace-only strings. */
    @Provide
    Arbitrary<String> blankStrings() {
        return Arbitraries.of(
                (String) null,
                "",
                " ",
                "   ",
                "\t",
                "\n",
                "  \t  \n  "
        );
    }

    /** Generates valid recipient strings: non-blank, length 1–320. */
    @Provide
    Arbitrary<String> validRecipients() {
        return Arbitraries.strings()
                .withChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789@._-+")
                .ofMinLength(1)
                .ofMaxLength(320)
                .filter(s -> !s.isBlank());
    }

    /** Generates valid subject strings: non-blank, length 1–255. */
    @Provide
    Arbitrary<String> validSubjects() {
        return Arbitraries.strings()
                .withChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 !?")
                .ofMinLength(1)
                .ofMaxLength(255)
                .filter(s -> !s.isBlank());
    }

    /** Generates valid body strings: non-blank, length 1–10,000. */
    @Provide
    Arbitrary<String> validBodies() {
        return Arbitraries.strings()
                .withChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 .,!?-_@#$%")
                .ofMinLength(1)
                .ofMaxLength(10_000)
                .filter(s -> !s.isBlank());
    }

    /**
     * Generates body strings with a unique "BODY_SENTINEL_XYZ_" prefix so the body
     * value is guaranteed to be distinct from recipient, subject, channel name, or
     * notification ID — preventing false positives in Property 7 log-body checks.
     */
    @Provide
    Arbitrary<String> uniqueBodies() {
        return Arbitraries.strings()
                .withChars("abcdefghijklmnopqrstuvwxyz0123456789")
                .ofMinLength(5)
                .ofMaxLength(50)
                .map(s -> "BODY_SENTINEL_XYZ_" + s);
    }

    /** Generates non-blank exception messages. */
    @Provide
    Arbitrary<String> exceptionMessages() {
        return Arbitraries.strings()
                .withChars("abcdefghijklmnopqrstuvwxyz0123456789 .:_-")
                .ofMinLength(1)
                .ofMaxLength(200)
                .filter(s -> !s.isBlank());
    }
}
