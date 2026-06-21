package com.notifier.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * MongoDB document mapping for a notification, stored in the {@code notifications} collection.
 *
 * <p>Field names follow the design document schema (camelCase), with the document
 * {@code _id} mapped to the {@link #id} field.
 */
@Document(collection = "notifications")
public class MongoNotification {

    @Id
    private String id;

    @Field("recipient")
    private String recipient;

    @Field("subject")
    private String subject;

    @Field("body")
    private String body;

    /** Stored as the enum name string, e.g. {@code "EMAIL"}. */
    @Field("channel")
    private String channel;

    /** Stored as the enum name string, e.g. {@code "SENT"}. */
    @Field("status")
    private String status;

    /** ISO-8601 UTC instant. Spring Data MongoDB serialises {@link Instant} natively. */
    @Field("createdAt")
    private Instant createdAt;

    /** ISO-8601 UTC instant. */
    @Field("updatedAt")
    private Instant updatedAt;

    /** No-arg constructor required by Spring Data MongoDB. */
    public MongoNotification() {}

    // -------------------------------------------------------------------------
    // Getters and setters
    // -------------------------------------------------------------------------

    public String getId()            { return id; }
    public void   setId(String id)   { this.id = id; }

    public String getRecipient()                  { return recipient; }
    public void   setRecipient(String recipient)   { this.recipient = recipient; }

    public String getSubject()                 { return subject; }
    public void   setSubject(String subject)   { this.subject = subject; }

    public String getBody()              { return body; }
    public void   setBody(String body)   { this.body = body; }

    public String getChannel()                 { return channel; }
    public void   setChannel(String channel)   { this.channel = channel; }

    public String getStatus()                { return status; }
    public void   setStatus(String status)   { this.status = status; }

    public Instant getCreatedAt()                  { return createdAt; }
    public void    setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt()                  { return updatedAt; }
    public void    setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
