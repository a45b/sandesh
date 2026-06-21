package com.notifier.starter;

import com.notifier.core.DefaultNotificationService;
import com.notifier.core.NotificationService;
import com.notifier.jpa.JpaNotificationRepository;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Boot auto-configuration for the JPA-backed {@link NotificationService}.
 *
 * <p>This configuration fires only when:
 * <ol>
 *   <li>{@code JpaRepository} (Spring Data JPA) is on the classpath — indicating that
 *       the {@code notifier-jpa} module is available; and</li>
 *   <li>no {@link NotificationService} bean has already been registered in the
 *       application context — allowing host applications to override the default wiring.</li>
 * </ol>
 *
 * <p>{@link JpaNotificationRepository} is annotated with {@code @Repository}, so Spring
 * creates and injects it automatically (including the package-private
 * {@code SpringDataJpaNotificationRepository} proxy). This configuration then wraps it
 * in a {@link DefaultNotificationService} and exposes that as the primary
 * {@code NotificationService} bean.
 *
 * <p>Requirement 6.1: When Notifier_JPA is on the classpath and no
 * {@code NotificationService} bean is already registered, the Notifier_Starter SHALL
 * auto-configure a {@code NotificationService} bean backed by the JPA
 * {@code NotificationRepository} implementation.
 */
@AutoConfiguration
@ConditionalOnClass(JpaRepository.class)
@ConditionalOnMissingBean(NotificationService.class)
public class NotifierJpaAutoConfiguration {

    /**
     * Creates a {@link NotificationService} backed by the JPA persistence layer.
     *
     * <p>Spring injects {@link JpaNotificationRepository} via its {@code @Repository}
     * stereotype; the {@code SpringDataJpaNotificationRepository} proxy (which is
     * package-private inside {@code notifier-jpa}) is resolved and injected by Spring
     * automatically when the context starts.
     *
     * @param jpaNotificationRepository the JPA-backed repository; injected by Spring
     * @return a fully wired {@link DefaultNotificationService}
     */
    @Bean
    public NotificationService notificationService(JpaNotificationRepository jpaNotificationRepository) {
        return new DefaultNotificationService(jpaNotificationRepository);
    }
}
