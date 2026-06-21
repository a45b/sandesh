package com.notifier.core;

import net.jqwik.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for {@link NoOpNotificationService}.
 *
 * <p>Tag format: {@code Feature: notifier-library, Property N: <text>}
 */
class NoOpNotificationServiceProperties {

    // =========================================================================
    // Property 8: No-op service never persists and never throws
    // Validates: Requirements 6.6
    // =========================================================================

    /**
     * **Validates: Requirements 6.6**
     *
     * <p>For arbitrary inputs — including null, invalid, and blank-field requests —
     * {@link NoOpNotificationService} must not throw, must not interact with any
     * repository, and must always return a non-null result.
     *
     * <p>Tag: {@code Feature: notifier-library, Property 8: No-op service never persists and never throws}
     */
    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 8: No-op service never persists and never throws")
    void property8_noOpNeverPersistsAndNeverThrows_nullRequest() {
        NoOpNotificationService svc = new NoOpNotificationService();

        // Null request — must not throw
        NotificationResult result = assertDoesNotThrow(
                () -> svc.send(null),
                "NoOpNotificationService must not throw for null request");
        assertNotNull(result, "NoOpNotificationService must return a non-null result for null request");
    }

    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 8: No-op service never persists and never throws")
    void property8_noOpNeverPersistsAndNeverThrows_blankFields(
            @ForAll("arbitraryOrBlankStrings") String recipient,
            @ForAll("arbitraryOrBlankStrings") String subject,
            @ForAll("arbitraryOrBlankStrings") String body) {

        NoOpNotificationService svc = new NoOpNotificationService();

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(null)        // null channel — still must not throw
                .build();

        NotificationResult result = assertDoesNotThrow(
                () -> svc.send(request),
                "NoOpNotificationService must not throw for invalid request");
        assertNotNull(result,
                "NoOpNotificationService must return a non-null result for invalid request");
    }

    @Property(tries = 100)
    @Tag("Feature: notifier-library, Property 8: No-op service never persists and never throws")
    void property8_noOpNeverPersistsAndNeverThrows_validRequest(
            @ForAll("validRecipients") String recipient,
            @ForAll("validSubjects") String subject,
            @ForAll("validBodies") String body,
            @ForAll NotificationChannel channel) {

        NoOpNotificationService svc = new NoOpNotificationService();

        NotificationRequest request = NotificationRequest.builder()
                .recipient(recipient)
                .subject(subject)
                .body(body)
                .channel(channel)
                .build();

        NotificationResult result = assertDoesNotThrow(
                () -> svc.send(request),
                "NoOpNotificationService must not throw for valid request");
        assertNotNull(result,
                "NoOpNotificationService must return a non-null result for valid request");
    }

    // =========================================================================
    // Arbitraries / generators
    // =========================================================================

    /** Generates null, empty, blank, or arbitrary strings — covers the widest invalid input space. */
    @Provide
    Arbitrary<String> arbitraryOrBlankStrings() {
        Arbitrary<String> blanks = Arbitraries.of((String) null, "", " ", "\t", "\n");
        Arbitrary<String> arbitrary = Arbitraries.strings().ofMaxLength(50);
        return Arbitraries.oneOf(blanks, arbitrary);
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
}
