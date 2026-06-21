package com.notifier.dynamodb;

import com.notifier.core.Notification;
import com.notifier.core.NotificationChannel;
import com.notifier.core.NotificationRepository;
import com.notifier.core.NotificationStatus;
import com.notifier.core.NotificationPersistenceException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

import java.time.Instant;

/**
 * {@link NotificationRepository} implementation backed by Amazon DynamoDB.
 *
 * <p>Uses the AWS SDK v2 DynamoDB Enhanced Client to map {@link DynamoNotification}
 * POJOs to and from the {@code notifications} table. The table must have {@code id}
 * (String) as its partition key — no sort key is required.
 *
 * <p>Timestamps are converted to ISO-8601 UTC strings via {@link Instant#toString()},
 * which always produces the canonical {@code "...Z"} format.
 *
 * <p>This class is intentionally free of Spring annotations so that
 * {@code notifier-core} remains usable outside of a Spring context; wiring is
 * handled by the auto-configuration in {@code notifier-spring-boot-starter}.
 */
public class DynamoNotificationRepository implements NotificationRepository {

    static final String TABLE_NAME = "notifications";

    private final DynamoDbTable<DynamoNotification> table;

    /**
     * Creates a repository backed by the given {@link DynamoDbEnhancedClient}.
     *
     * @param enhancedClient the AWS SDK v2 Enhanced Client; must not be {@code null}
     */
    public DynamoNotificationRepository(DynamoDbEnhancedClient enhancedClient) {
        this.table = enhancedClient.table(TABLE_NAME, TableSchema.fromBean(DynamoNotification.class));
    }

    /**
     * Package-private constructor for testing — accepts a pre-built
     * {@link DynamoDbTable} so that tests can supply a mock or a LocalStack-backed
     * table without going through the full client setup.
     */
    DynamoNotificationRepository(DynamoDbTable<DynamoNotification> table) {
        this.table = table;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Converts the domain {@link Notification} to a {@link DynamoNotification},
     * calls {@code putItem}, then converts the stored item back to a
     * {@link Notification} and returns it.
     *
     * @throws NotificationPersistenceException if the DynamoDB operation fails
     */
    @Override
    public Notification save(Notification notification) {
        try {
            DynamoNotification item = toItem(notification);
            table.putItem(item);
            return toDomain(item);
        } catch (Exception ex) {
            throw new NotificationPersistenceException(
                    "Failed to persist notification to DynamoDB: " + ex.getMessage(), ex);
        }
    }

    // -------------------------------------------------------------------------
    // Mapping helpers
    // -------------------------------------------------------------------------

    /**
     * Converts a domain {@link Notification} to a {@link DynamoNotification} item.
     */
    private static DynamoNotification toItem(Notification n) {
        DynamoNotification item = new DynamoNotification();
        item.setId(n.getId());
        item.setRecipient(n.getRecipient());
        item.setSubject(n.getSubject());
        item.setBody(n.getBody());
        item.setChannel(n.getChannel() != null ? n.getChannel().name() : null);
        item.setStatus(n.getStatus() != null ? n.getStatus().name() : null);
        item.setCreatedAt(n.getCreatedAt() != null ? n.getCreatedAt().toString() : null);
        item.setUpdatedAt(n.getUpdatedAt() != null ? n.getUpdatedAt().toString() : null);
        return item;
    }

    /**
     * Converts a {@link DynamoNotification} item back to a domain {@link Notification}.
     */
    private static Notification toDomain(DynamoNotification item) {
        return Notification.builder()
                .id(item.getId())
                .recipient(item.getRecipient())
                .subject(item.getSubject())
                .body(item.getBody())
                .channel(item.getChannel() != null
                        ? NotificationChannel.valueOf(item.getChannel()) : null)
                .status(item.getStatus() != null
                        ? NotificationStatus.valueOf(item.getStatus()) : null)
                .createdAt(item.getCreatedAt() != null
                        ? Instant.parse(item.getCreatedAt()) : null)
                .updatedAt(item.getUpdatedAt() != null
                        ? Instant.parse(item.getUpdatedAt()) : null)
                .build();
    }
}
