package com.notifier.dynamodb;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

/**
 * DynamoDB-mapped POJO for a notification record in the {@code notifications} table.
 *
 * <p>Timestamps ({@code createdAt}, {@code updatedAt}) are stored as ISO-8601 UTC
 * strings (e.g. {@code "2024-01-15T10:30:00Z"}) so they sort lexicographically and
 * remain human-readable without a custom converter.
 *
 * <p>Enum fields ({@code channel}, {@code status}) are stored as their {@link Enum#name()}
 * string values.
 */
@DynamoDbBean
public class DynamoNotification {

    private String id;
    private String recipient;
    private String subject;
    private String body;
    private String channel;   // NotificationChannel.name()
    private String status;    // NotificationStatus.name()
    private String createdAt; // ISO-8601 UTC string
    private String updatedAt; // ISO-8601 UTC string

    /** No-arg constructor required by the DynamoDB Enhanced Client bean mapper. */
    public DynamoNotification() {}

    // -------------------------------------------------------------------------
    // id — partition key
    // -------------------------------------------------------------------------

    @DynamoDbPartitionKey
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    // -------------------------------------------------------------------------
    // Standard attributes
    // -------------------------------------------------------------------------

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // -------------------------------------------------------------------------
    // Timestamp attributes — ISO-8601 UTC strings
    // -------------------------------------------------------------------------

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
