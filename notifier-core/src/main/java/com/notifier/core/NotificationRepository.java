package com.notifier.core;

/**
 * Persistence abstraction for {@link Notification} records.
 *
 * <p>Each storage module ({@code notifier-jpa}, {@code notifier-mongo},
 * {@code notifier-dynamodb}) provides its own implementation of this interface.
 *
 * <p>This interface is intentionally free of any Spring framework types so that
 * {@code notifier-core} remains usable outside of a Spring context.
 *
 * @see Notification
 */
public interface NotificationRepository {

    /**
     * Persist the given {@link Notification} and return the saved instance.
     *
     * <p>Implementations may enrich the returned object (e.g. with a generated
     * identifier or server-assigned timestamps), so callers MUST use the returned
     * value rather than the argument after this call.
     *
     * @param notification the notification to persist; must not be {@code null}
     * @return the saved notification, never {@code null}
     */
    Notification save(Notification notification);
}
