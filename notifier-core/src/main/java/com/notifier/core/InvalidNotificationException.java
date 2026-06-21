package com.notifier.core;

/**
 * Thrown by {@link NotificationService} when a {@link NotificationRequest}
 * fails validation — for example, when a required field is null, empty, blank,
 * or exceeds its maximum length.
 *
 * <p>Persistence is never attempted when this exception is thrown.
 */
public class InvalidNotificationException extends RuntimeException {

    /**
     * Constructs an {@code InvalidNotificationException} with the given detail message.
     *
     * @param message description of the validation failure
     */
    public InvalidNotificationException(String message) {
        super(message);
    }
}
