package com.notifier.mongo;

import com.notifier.core.Notification;
import com.notifier.core.NotificationChannel;
import com.notifier.core.NotificationStatus;

/**
 * Converts between the {@link Notification} domain entity and the
 * {@link MongoNotification} MongoDB document.
 *
 * <p>This is a pure stateless utility class with no Spring dependency, so it can
 * be instantiated with {@code new MongoNotificationMapper()} without a container.
 */
public class MongoNotificationMapper {

    /**
     * Maps a {@link Notification} domain object to a {@link MongoNotification} document
     * ready for persistence.
     *
     * @param notification the domain object; must not be {@code null}
     * @return a new {@link MongoNotification} populated from the domain object
     */
    public MongoNotification toDocument(Notification notification) {
        MongoNotification doc = new MongoNotification();
        doc.setId(notification.getId());
        doc.setRecipient(notification.getRecipient());
        doc.setSubject(notification.getSubject());
        doc.setBody(notification.getBody());
        doc.setChannel(notification.getChannel() != null
                ? notification.getChannel().name() : null);
        doc.setStatus(notification.getStatus() != null
                ? notification.getStatus().name() : null);
        doc.setCreatedAt(notification.getCreatedAt());
        doc.setUpdatedAt(notification.getUpdatedAt());
        return doc;
    }

    /**
     * Maps a {@link MongoNotification} document to a {@link Notification} domain object.
     *
     * @param doc the MongoDB document; must not be {@code null}
     * @return a new {@link Notification} populated from the document
     */
    public Notification toDomain(MongoNotification doc) {
        return Notification.builder()
                .id(doc.getId())
                .recipient(doc.getRecipient())
                .subject(doc.getSubject())
                .body(doc.getBody())
                .channel(doc.getChannel() != null
                        ? NotificationChannel.valueOf(doc.getChannel()) : null)
                .status(doc.getStatus() != null
                        ? NotificationStatus.valueOf(doc.getStatus()) : null)
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }
}
