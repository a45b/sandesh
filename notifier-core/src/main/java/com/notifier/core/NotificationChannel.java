package com.notifier.core;

/**
 * Identifies the delivery channel for a notification.
 *
 * <p>Each constant represents a distinct channel through which a notification
 * may be dispatched. The core library is transport-agnostic — it records and
 * validates the requested channel but does not perform actual delivery.
 *
 * <ul>
 *   <li>{@link #EMAIL}  – electronic mail</li>
 *   <li>{@link #SMS}    – short-message service / text message</li>
 *   <li>{@link #PUSH}   – mobile or browser push notification</li>
 *   <li>{@link #IN_APP} – notification surfaced inside the host application's UI</li>
 * </ul>
 */
public enum NotificationChannel {

    /** Electronic mail channel. */
    EMAIL,

    /** Short-message service (text message) channel. */
    SMS,

    /** Mobile or browser push-notification channel. */
    PUSH,

    /** In-application notification channel. */
    IN_APP
}
