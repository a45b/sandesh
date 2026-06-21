package com.notifier.jpa;

import com.notifier.core.Notification;
import com.notifier.core.NotificationChannel;
import com.notifier.core.NotificationStatus;

/**
 * Converts between the {@link Notification} domain object and the
 * {@link JpaNotification} JPA entity.
 *
 * <p>This is a stateless utility class; all methods are static.
 * It is package-private and intended solely for use by
 * {@link JpaNotificationRepository}.
 */
class JpaNotificationMapper {

    private JpaNotificationMapper() {
        // utility class — no instances
    }

    /**
     * Map a domain {@link Notification} to a {@link JpaNotification} entity
     * ready for persistence.
     *
     * @param notification the domain object to convert; must not be {@code null}
     * @return a new {@link JpaNotification} with all fields populated
     */
    static JpaNotification toEntity(Notification notification) {
        JpaNotification entity = new JpaNotification();
        entity.setId(notification.getId());
        entity.setRecipient(notification.getRecipient());
        entity.setSubject(notification.getSubject());
        entity.setBody(notification.getBody());
        entity.setChannel(notification.getChannel().name());
        entity.setStatus(notification.getStatus().name());
        entity.setCreatedAt(notification.getCreatedAt());
        entity.setUpdatedAt(notification.getUpdatedAt());
        return entity;
    }

    /**
     * Map a {@link JpaNotification} entity back to a domain {@link Notification}.
     *
     * @param entity the JPA entity to convert; must not be {@code null}
     * @return a new {@link Notification} with all fields populated
     */
    static Notification toDomain(JpaNotification entity) {
        return Notification.builder()
                .id(entity.getId())
                .recipient(entity.getRecipient())
                .subject(entity.getSubject())
                .body(entity.getBody())
                .channel(NotificationChannel.valueOf(entity.getChannel()))
                .status(NotificationStatus.valueOf(entity.getStatus()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
