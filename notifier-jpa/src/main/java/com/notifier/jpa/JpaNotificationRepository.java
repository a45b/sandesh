package com.notifier.jpa;

import com.notifier.core.Notification;
import com.notifier.core.NotificationPersistenceException;
import com.notifier.core.NotificationRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;

/**
 * JPA-backed implementation of {@link NotificationRepository}.
 *
 * <p>Delegates persistence to {@link SpringDataJpaNotificationRepository} and
 * uses {@link JpaNotificationMapper} to convert between the domain model and
 * the JPA entity. Any Spring {@link DataAccessException} is caught and wrapped
 * in a {@link NotificationPersistenceException} so that the caller (which
 * depends only on {@code notifier-core}) never sees Spring infrastructure types.
 *
 * <p>This class is the only public-facing type in {@code notifier-jpa} that
 * relates to persistence; the Spring Data interface and mapper are
 * package-private implementation details.
 *
 * <p>Requirement 3.4: The Notifier_JPA module maps the Notification domain
 * object to the relational {@code notifications} table.
 */
@Repository
public class JpaNotificationRepository implements NotificationRepository {

    private final SpringDataJpaNotificationRepository springRepo;

    /**
     * Constructs a {@code JpaNotificationRepository} backed by the given
     * Spring Data repository.
     *
     * @param springRepo the underlying Spring Data JPA repository; must not be {@code null}
     */
    public JpaNotificationRepository(SpringDataJpaNotificationRepository springRepo) {
        this.springRepo = springRepo;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Converts {@code notification} to a {@link JpaNotification} entity,
     * delegates to the Spring Data repository, converts the result back to a
     * domain object, and returns it.
     *
     * @throws NotificationPersistenceException if a {@link DataAccessException}
     *         is raised by the underlying JPA layer
     */
    @Override
    public Notification save(Notification notification) {
        try {
            JpaNotification entity = JpaNotificationMapper.toEntity(notification);
            JpaNotification saved  = springRepo.save(entity);
            return JpaNotificationMapper.toDomain(saved);
        } catch (DataAccessException ex) {
            throw new NotificationPersistenceException(
                    "Failed to persist notification with id=" + notification.getId(), ex);
        }
    }
}
