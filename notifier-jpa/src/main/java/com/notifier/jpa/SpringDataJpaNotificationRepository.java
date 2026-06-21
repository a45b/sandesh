package com.notifier.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Internal Spring Data JPA repository for {@link JpaNotification} entities.
 *
 * <p>This interface is an implementation detail of {@code notifier-jpa} and is
 * NOT part of the public API. Callers outside this module should interact with
 * {@link JpaNotificationRepository}, which implements
 * {@link com.notifier.core.NotificationRepository}.
 */
interface SpringDataJpaNotificationRepository extends JpaRepository<JpaNotification, String> {
    // Spring Data JPA provides all required CRUD operations via JpaRepository.
}
