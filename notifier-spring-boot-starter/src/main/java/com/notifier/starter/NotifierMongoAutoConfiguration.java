package com.notifier.starter;

import com.notifier.core.DefaultNotificationService;
import com.notifier.core.NotificationService;
import com.notifier.mongo.MongoNotificationMapper;
import com.notifier.mongo.MongoNotificationRepository;
import com.notifier.mongo.SpringDataMongoNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.util.ClassUtils;

/**
 * Spring Boot auto-configuration for the MongoDB-backed {@link NotificationService}.
 *
 * <p>This configuration activates only when:
 * <ul>
 *   <li>{@code spring-data-mongodb} (i.e. {@link MongoRepository}) is on the classpath, and</li>
 *   <li>no {@link NotificationService} bean has already been registered by another
 *       configuration (notably {@link NotifierJpaAutoConfiguration}).</li>
 * </ul>
 *
 * <p>When both JPA and MongoDB are on the classpath simultaneously,
 * {@link NotifierJpaAutoConfiguration} runs first (honoured by {@code @AutoConfigureAfter})
 * and its bean satisfies the {@code @ConditionalOnMissingBean} guard, so this class is
 * skipped. A WARN-level log message is emitted inside the {@code @Bean} method to
 * surface the situation in cases where JPA has not yet registered its bean at condition
 * evaluation time (defensive path).
 *
 * <p>Requirements: 6.2, 6.3
 */
@AutoConfiguration
@AutoConfigureAfter(NotifierJpaAutoConfiguration.class)
@ConditionalOnClass(MongoRepository.class)
@ConditionalOnMissingBean(NotificationService.class)
public class NotifierMongoAutoConfiguration {

    private static final Logger log =
            LoggerFactory.getLogger(NotifierMongoAutoConfiguration.class);

    /**
     * Creates a {@link NotificationService} backed by the MongoDB persistence layer.
     *
     * <p>If Spring Data JPA is also on the classpath, a WARN message is emitted to
     * inform the operator that the JPA module should normally take precedence. This
     * path is reached only when the JPA auto-configuration did not register its bean
     * first (e.g. the JPA module is present but its own conditions were not met).
     *
     * @param springDataRepo the internal Spring Data MongoDB repository
     * @return a fully configured {@link DefaultNotificationService}
     */
    @Bean
    public NotificationService notificationService(
            SpringDataMongoNotificationRepository springDataRepo) {

        if (ClassUtils.isPresent(
                "org.springframework.data.jpa.repository.JpaRepository",
                getClass().getClassLoader())) {
            log.warn("Notifier: both notifier-jpa and notifier-mongo are on the classpath. "
                    + "Notifier_JPA takes precedence over Notifier_Mongo. "
                    + "The MongoDB-backed NotificationService is being registered because "
                    + "the JPA-backed bean was not found — verify your configuration.");
        }

        MongoNotificationMapper mapper = new MongoNotificationMapper();
        MongoNotificationRepository repository =
                new MongoNotificationRepository(springDataRepo, mapper);
        return new DefaultNotificationService(repository);
    }
}
