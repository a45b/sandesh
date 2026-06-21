package com.notifier.core;

/**
 * Primary API for sending notifications.
 *
 * <p>Implementations validate the incoming {@link NotificationRequest}, persist a
 * {@link Notification} record via a {@link NotificationRepository}, and return a
 * {@link NotificationResult} summarising the outcome.
 *
 * <p>This interface is intentionally free of any Spring framework types so that
 * {@code notifier-core} can be used outside of a Spring context.
 *
 * <p>Exceptional behaviour:
 * <ul>
 *   <li>{@link InvalidNotificationException} – thrown when the request fails validation
 *       (null/blank fields, null channel). Persistence is never attempted in this case.</li>
 *   <li>{@link NotificationPersistenceException} – thrown when the underlying repository
 *       raises an error during the save operation.</li>
 * </ul>
 */
public interface NotificationService {

    /**
     * Send a notification described by the given request.
     *
     * @param request the notification request; must not be {@code null} and all
     *                fields must satisfy the validation rules documented on
     *                {@link NotificationRequest}
     * @return a {@link NotificationResult} with status {@code SENT} and the
     *         generated notification ID on success
     * @throws InvalidNotificationException     if any required field is null, empty,
     *                                          or blank, or if {@code channel} is null
     * @throws NotificationPersistenceException if the repository fails to persist
     *                                          the notification record
     */
    NotificationResult send(NotificationRequest request);
}
