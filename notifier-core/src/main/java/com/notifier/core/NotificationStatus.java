package com.notifier.core;

/**
 * Represents the lifecycle status of a notification.
 *
 * <ul>
 *   <li>{@link #PENDING} – the notification has been created but not yet persisted
 *       or delivered.</li>
 *   <li>{@link #SENT}    – the notification was successfully persisted (and, in future
 *       phases, dispatched to the delivery channel).</li>
 *   <li>{@link #FAILED}  – an error occurred during persistence or delivery.</li>
 * </ul>
 */
public enum NotificationStatus {

    /** Notification has been created but not yet processed. */
    PENDING,

    /** Notification was successfully processed and persisted. */
    SENT,

    /** Notification processing failed. */
    FAILED
}
