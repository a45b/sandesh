package com.notifier.core;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable value object that describes the outcome of a
 * {@link NotificationService#send(NotificationRequest)} call.
 *
 * <p>Instances are created through the nested {@link Builder}:
 * <pre>{@code
 * NotificationResult result = NotificationResult.builder()
 *         .notificationId(UUID.randomUUID().toString())
 *         .status(NotificationStatus.SENT)
 *         .sentAt(Instant.now())
 *         .build();
 * }</pre>
 */
public final class NotificationResult {

    private final String notificationId;
    private final NotificationStatus status;
    private final Instant sentAt;

    private NotificationResult(Builder builder) {
        this.notificationId = builder.notificationId;
        this.status         = builder.status;
        this.sentAt         = builder.sentAt;
    }

    /**
     * Returns the generated notification ID (UUID string) that matches the
     * {@code id} of the persisted {@code Notification} record.
     */
    public String getNotificationId() { return notificationId; }

    /** Returns the lifecycle status of the notification. */
    public NotificationStatus getStatus() { return status; }

    /**
     * Returns the instant at which the notification was persisted, which
     * corresponds to the {@code createdAt} field of the persisted record.
     */
    public Instant getSentAt() { return sentAt; }

    /** Creates and returns a new {@link Builder} for constructing a {@code NotificationResult}. */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NotificationResult that)) return false;
        return Objects.equals(notificationId, that.notificationId)
                && status == that.status
                && Objects.equals(sentAt, that.sentAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(notificationId, status, sentAt);
    }

    @Override
    public String toString() {
        return "NotificationResult{notificationId='" + notificationId
                + "', status=" + status
                + ", sentAt=" + sentAt + '}';
    }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    /** Builder for {@link NotificationResult}. */
    public static final class Builder {

        private String notificationId;
        private NotificationStatus status;
        private Instant sentAt;

        private Builder() {}

        public Builder notificationId(String notificationId) {
            this.notificationId = Objects.requireNonNull(notificationId, "notificationId must not be null");
            return this;
        }

        public Builder status(NotificationStatus status) {
            this.status = Objects.requireNonNull(status, "status must not be null");
            return this;
        }

        public Builder sentAt(Instant sentAt) {
            this.sentAt = Objects.requireNonNull(sentAt, "sentAt must not be null");
            return this;
        }

        public NotificationResult build() {
            Objects.requireNonNull(notificationId, "notificationId must not be null");
            Objects.requireNonNull(status,         "status must not be null");
            Objects.requireNonNull(sentAt,         "sentAt must not be null");
            return new NotificationResult(this);
        }
    }
}
