package com.notifier.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * JPA entity mapping the {@code notifications} relational table.
 *
 * <p>Column names and lengths match the Flyway migration script
 * {@code V1__create_notifications_table.sql} exactly (Requirement 5.1, 5.2).
 *
 * <p>This class is an internal implementation detail of {@code notifier-jpa}
 * and is not part of the public API. Domain objects are converted via
 * {@link JpaNotificationMapper}.
 */
@Entity
@Table(name = "notifications")
public class JpaNotification {

    /** UUID string — primary key (VARCHAR 36). */
    @Id
    @Column(name = "id", nullable = false, length = 36)
    private String id;

    /** Notification recipient address / identifier (VARCHAR 512). */
    @Column(name = "recipient", nullable = false, length = 512)
    private String recipient;

    /** Notification subject line (VARCHAR 1024). */
    @Column(name = "subject", nullable = false, length = 1024)
    private String subject;

    /**
     * Notification body text (TEXT — no explicit length cap at the JPA level;
     * the column type is TEXT in the migration script).
     */
    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    /** Delivery channel name stored as its enum string (VARCHAR 64). */
    @Column(name = "channel", nullable = false, length = 64)
    private String channel;

    /**
     * Notification lifecycle status stored as its enum string (VARCHAR 64).
     * The {@code CHECK} constraint on allowed values is enforced at the DB
     * level by the Flyway migration script.
     */
    @Column(name = "status", nullable = false, length = 64)
    private String status;

    /** UTC instant the record was first inserted (TIMESTAMP WITH TIME ZONE). */
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** UTC instant the record was last written (TIMESTAMP WITH TIME ZONE). */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** No-arg constructor required by JPA specification. */
    public JpaNotification() {}

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    public String getId()        { return id; }
    public String getRecipient() { return recipient; }
    public String getSubject()   { return subject; }
    public String getBody()      { return body; }
    public String getChannel()   { return channel; }
    public String getStatus()    { return status; }
    public Instant getCreatedAt(){ return createdAt; }
    public Instant getUpdatedAt(){ return updatedAt; }

    // -------------------------------------------------------------------------
    // Setters
    // -------------------------------------------------------------------------

    public void setId(String id)               { this.id = id; }
    public void setRecipient(String recipient) { this.recipient = recipient; }
    public void setSubject(String subject)     { this.subject = subject; }
    public void setBody(String body)           { this.body = body; }
    public void setChannel(String channel)     { this.channel = channel; }
    public void setStatus(String status)       { this.status = status; }
    public void setCreatedAt(Instant createdAt){ this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt){ this.updatedAt = updatedAt; }
}
