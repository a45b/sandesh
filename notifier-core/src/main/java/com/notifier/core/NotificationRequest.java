package com.notifier.core;

import java.util.Objects;

/**
 * Immutable value object that carries all the data needed to send a notification.
 *
 * <p>Instances are created through the nested {@link Builder}:
 * <pre>{@code
 * NotificationRequest request = NotificationRequest.builder()
 *         .recipient("user@example.com")
 *         .subject("Hello")
 *         .body("Welcome to the platform!")
 *         .channel(NotificationChannel.EMAIL)
 *         .build();
 * }</pre>
 *
 * <p>Validation of field values (blank checks, length limits, null channel) is the
 * responsibility of {@link NotificationService} implementations, not this class.
 *
 * <p>Field constraints (enforced by {@link NotificationService}):
 * <ul>
 *   <li>{@code recipient} – non-null, 1–320 characters (RFC 5321 email max)</li>
 *   <li>{@code subject}   – non-null, 1–255 characters</li>
 *   <li>{@code body}      – non-null, 1–10,000 characters</li>
 *   <li>{@code channel}   – non-null {@link NotificationChannel}</li>
 * </ul>
 */
public final class NotificationRequest {

    private final String recipient;
    private final String subject;
    private final String body;
    private final NotificationChannel channel;

    private NotificationRequest(Builder builder) {
        this.recipient = builder.recipient;
        this.subject   = builder.subject;
        this.body      = builder.body;
        this.channel   = builder.channel;
    }

    /** Returns the notification recipient (e.g. an e-mail address or phone number). */
    public String getRecipient() { return recipient; }

    /** Returns the notification subject line. */
    public String getSubject() { return subject; }

    /** Returns the notification body text. */
    public String getBody() { return body; }

    /** Returns the delivery channel for this notification. */
    public NotificationChannel getChannel() { return channel; }

    /**
     * Creates and returns a new {@link Builder} for constructing a
     * {@code NotificationRequest}.
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NotificationRequest that)) return false;
        return Objects.equals(recipient, that.recipient)
                && Objects.equals(subject, that.subject)
                && Objects.equals(body, that.body)
                && channel == that.channel;
    }

    @Override
    public int hashCode() {
        return Objects.hash(recipient, subject, body, channel);
    }

    @Override
    public String toString() {
        // body is intentionally excluded to avoid logging sensitive content
        return "NotificationRequest{recipient='" + recipient
                + "', subject='" + subject
                + "', channel=" + channel + '}';
    }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    /** Builder for {@link NotificationRequest}. */
    public static final class Builder {

        private String recipient;
        private String subject;
        private String body;
        private NotificationChannel channel;

        private Builder() {}

        public Builder recipient(String recipient) {
            this.recipient = recipient;
            return this;
        }

        public Builder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public Builder channel(NotificationChannel channel) {
            this.channel = channel;
            return this;
        }

        public NotificationRequest build() {
            return new NotificationRequest(this);
        }
    }
}
