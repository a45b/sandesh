package com.notifier.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Example-based unit tests for {@link DefaultNotificationService}.
 *
 * <p>These tests cover specific scenarios that demonstrate correct behaviour.
 * Property-based tests are in {@link DefaultNotificationServiceProperties}.
 */
@ExtendWith(MockitoExtension.class)
class DefaultNotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    private DefaultNotificationService service;

    @BeforeEach
    void setUp() {
        service = new DefaultNotificationService(repository);
    }

    // -------------------------------------------------------------------------
    // Happy path
    // -------------------------------------------------------------------------

    @Test
    void send_validRequest_returnsSentResult() {
        // Arrange
        Notification saved = Notification.builder()
                .id("test-id-123")
                .recipient("user@example.com")
                .subject("Hello")
                .body("Welcome!")
                .channel(NotificationChannel.EMAIL)
                .status(NotificationStatus.SENT)
                .createdAt(Instant.parse("2024-01-01T00:00:00Z"))
                .updatedAt(Instant.parse("2024-01-01T00:00:00Z"))
                .build();
        when(repository.save(any())).thenReturn(saved);

        NotificationRequest request = NotificationRequest.builder()
                .recipient("user@example.com")
                .subject("Hello")
                .body("Welcome!")
                .channel(NotificationChannel.EMAIL)
                .build();

        // Act
        NotificationResult result = service.send(request);

        // Assert
        assertEquals("test-id-123", result.getNotificationId());
        assertEquals(NotificationStatus.SENT, result.getStatus());
        assertEquals(Instant.parse("2024-01-01T00:00:00Z"), result.getSentAt());
        verify(repository).save(any());
    }

    // -------------------------------------------------------------------------
    // Null channel
    // -------------------------------------------------------------------------

    @Test
    void send_nullChannel_throwsInvalidNotificationException() {
        NotificationRequest request = NotificationRequest.builder()
                .recipient("user@example.com")
                .subject("Subject")
                .body("Body text")
                .channel(null)
                .build();

        assertThrows(InvalidNotificationException.class, () -> service.send(request));

        verifyNoInteractions(repository);
    }

    // -------------------------------------------------------------------------
    // Validation — recipient
    // -------------------------------------------------------------------------

    @Test
    void send_nullRecipient_throwsInvalidNotificationException() {
        NotificationRequest request = NotificationRequest.builder()
                .recipient(null)
                .subject("Subject")
                .body("Body")
                .channel(NotificationChannel.SMS)
                .build();

        assertThrows(InvalidNotificationException.class, () -> service.send(request));

        verifyNoInteractions(repository);
    }

    @Test
    void send_blankRecipient_throwsInvalidNotificationException() {
        NotificationRequest request = NotificationRequest.builder()
                .recipient("   ")
                .subject("Subject")
                .body("Body")
                .channel(NotificationChannel.SMS)
                .build();

        assertThrows(InvalidNotificationException.class, () -> service.send(request));

        verifyNoInteractions(repository);
    }

    @Test
    void send_recipientTooLong_throwsInvalidNotificationException() {
        String longRecipient = "a".repeat(321);
        NotificationRequest request = NotificationRequest.builder()
                .recipient(longRecipient)
                .subject("Subject")
                .body("Body")
                .channel(NotificationChannel.EMAIL)
                .build();

        assertThrows(InvalidNotificationException.class, () -> service.send(request));

        verifyNoInteractions(repository);
    }

    // -------------------------------------------------------------------------
    // Validation — subject
    // -------------------------------------------------------------------------

    @Test
    void send_blankSubject_throwsInvalidNotificationException() {
        NotificationRequest request = NotificationRequest.builder()
                .recipient("user@example.com")
                .subject("")
                .body("Body")
                .channel(NotificationChannel.EMAIL)
                .build();

        assertThrows(InvalidNotificationException.class, () -> service.send(request));

        verifyNoInteractions(repository);
    }

    // -------------------------------------------------------------------------
    // Validation — body
    // -------------------------------------------------------------------------

    @Test
    void send_blankBody_throwsInvalidNotificationException() {
        NotificationRequest request = NotificationRequest.builder()
                .recipient("user@example.com")
                .subject("Subject")
                .body("\t\n  ")
                .channel(NotificationChannel.EMAIL)
                .build();

        assertThrows(InvalidNotificationException.class, () -> service.send(request));

        verifyNoInteractions(repository);
    }

    // -------------------------------------------------------------------------
    // Persistence failure
    // -------------------------------------------------------------------------

    @Test
    void send_repositoryThrows_wrapsInNotificationPersistenceException() {
        RuntimeException cause = new RuntimeException("DB down");
        when(repository.save(any())).thenThrow(cause);

        NotificationRequest request = NotificationRequest.builder()
                .recipient("user@example.com")
                .subject("Subject")
                .body("Body text")
                .channel(NotificationChannel.PUSH)
                .build();

        NotificationPersistenceException thrown = assertThrows(
                NotificationPersistenceException.class,
                () -> service.send(request));
        assertEquals(cause, thrown.getCause());
    }
}
