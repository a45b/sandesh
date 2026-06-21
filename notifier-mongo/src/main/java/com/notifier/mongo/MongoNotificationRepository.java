package com.notifier.mongo;

import com.notifier.core.Notification;
import com.notifier.core.NotificationPersistenceException;
import com.notifier.core.NotificationRepository;
import org.springframework.dao.DataAccessException;

/**
 * MongoDB-backed implementation of {@link NotificationRepository}.
 *
 * <p>Delegates persistence to the internal Spring Data interface
 * {@link SpringDataMongoNotificationRepository} and uses
 * {@link MongoNotificationMapper} to convert between the domain entity and the
 * MongoDB document type.
 *
 * <p>Any {@link DataAccessException} thrown by Spring Data MongoDB is wrapped in a
 * {@link NotificationPersistenceException} so that callers remain isolated from
 * Spring-specific exception types.
 */
public class MongoNotificationRepository implements NotificationRepository {

    private final SpringDataMongoNotificationRepository springDataRepo;
    private final MongoNotificationMapper mapper;

    /**
     * Creates a new {@code MongoNotificationRepository}.
     *
     * @param springDataRepo the Spring Data MongoDB repository used for persistence
     * @param mapper         the mapper used to convert between domain and document types
     */
    public MongoNotificationRepository(
            SpringDataMongoNotificationRepository springDataRepo,
            MongoNotificationMapper mapper) {
        this.springDataRepo = springDataRepo;
        this.mapper = mapper;
    }

    /**
     * {@inheritDoc}
     *
     * @throws NotificationPersistenceException if a {@link DataAccessException} is
     *                                          raised during the MongoDB write
     */
    @Override
    public Notification save(Notification notification) {
        try {
            MongoNotification document = mapper.toDocument(notification);
            MongoNotification saved = springDataRepo.save(document);
            return mapper.toDomain(saved);
        } catch (DataAccessException ex) {
            throw new NotificationPersistenceException(
                    "Failed to persist notification to MongoDB: " + ex.getMessage(), ex);
        }
    }
}
