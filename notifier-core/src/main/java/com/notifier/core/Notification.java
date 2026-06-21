package com.notifier.core;

import java.time.Instant;

/**
 * Domain entity representing a single notification event.
 *
 * <p>This is a mutable class (not a record) so that persistence mappers in
 * downstream modules can set fields via setters after object construction.
 *
 * <p>Use {@link Notification#builder()} to obtain a fluent builder for
 * constructing instances with all fields set consistently.
 */
public class Notification {

    private String id;
    private String recipient;
    private String subject;
    private String body;
    private NotificationChannel channel;
    private NotificationStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    /** No-arg constructor required by some persistence mappers. */
    public Notification() {}

    private Notification(Builder builder) {
        this.id        = builder.id;
        this.recipient = builder.recipient;
        this.subject   = builder.subject;
        this.body      = builder.body;
        this.channel   = builder.channel;
        this.status    = builder.status;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    public String getId()                  { return id; }
    public String getRecipient()           { return recipient; }
    public String getSubject()             { return subject; }
    public String getBody()                { return body; }
    public NotificationChannel getChannel(){ return channel; }
    public NotificationStatus getStatus()  { return status; }
    public Instant getCreatedAt()          { return createdAt; }
    public Instant getUpdatedAt()          { return updatedAt; }

    // -------------------------------------------------------------------------
    // Setters
    // -------------------------------------------------------------------------

    public void setId(String id)                          { this.id = id; }
    public void setRecipient(String recipient)            { this.recipient = recipient; }
    public void setSubject(String subject)                { this.subject = subject; }
    public void setBody(String body)                      { this.body = body; }
    public void setChannel(NotificationChannel channel)   { this.channel = channel; }
    public void setStatus(NotificationStatus status)      { this.status = status; }
    public void setCreatedAt(Instant createdAt)           { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt)           { this.updatedAt = updatedAt; }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    /** Returns a new {@link Builder} for constructing a {@code Notification}. */
    public static Builder builder() {
        return new Builder();
    }

    /** Fluent builder for {@link Notification}. */
    public static final class Builder {

        private String id;
        private String recipient;
        private String subject;
        private String body;
        private NotificationChannel channel;
        private NotificationStatus status;
        private Instant createdAt;
        private Instant updatedAt;

        private Builder() {}

        public Builder id(String id)                          { this.id = id; return this; }
        public Builder recipient(String recipient)            { this.recipient = recipient; return this; }
        public Builder subject(String subject)                { this.subject = subject; return this; }
        public Builder body(String body)                      { this.body = body; return this; }
        public Builder channel(NotificationChannel channel)   { this.channel = channel; return this; }
        public Builder status(NotificationStatus status)      { this.status = status; return this; }
        public Builder createdAt(Instant createdAt)           { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt)           { this.updatedAt = updatedAt; return this; }

        public Notification build() {
            return new Notification(this);
        }
    }
}
