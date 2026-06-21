package com.notifier.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Internal Spring Data MongoDB repository for {@link MongoNotification} documents.
 *
 * <p>This interface is <em>not</em> part of the public API. Application code should
 * depend on {@link MongoNotificationRepository}, which implements the
 * {@code com.notifier.core.NotificationRepository} contract and uses this interface
 * as its delegate.
 */
interface SpringDataMongoNotificationRepository
        extends MongoRepository<MongoNotification, String> {
}
