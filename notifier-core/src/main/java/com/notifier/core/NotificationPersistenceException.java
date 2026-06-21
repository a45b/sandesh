package com.notifier.core;

/**
 * Thrown by {@link NotificationService} when the underlying
 * {@link NotificationRepository} raises an error while persisting a notification.
 *
 * <p>The original cause is always wrapped so that callers can inspect the
 * infrastructure-level failure if needed.
 */
public class NotificationPersistenceException extends RuntimeException {

    /**
     * Constructs a {@code NotificationPersistenceException} with the given
     * detail message and underlying cause.
     *
     * @param message human-readable description of the failure
     * @param cause   the original exception thrown by the repository
     */
    public NotificationPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
