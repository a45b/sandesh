package com.notifier.starter;

import com.notifier.core.DefaultNotificationService;
import com.notifier.core.NotificationService;
import com.notifier.dynamodb.DynamoNotificationRepository;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

/**
 * Spring Boot auto-configuration for the DynamoDB-backed {@link NotificationService}.
 *
 * <p>This configuration is activated only when:
 * <ol>
 *   <li>{@link DynamoDbEnhancedClient} is present on the classpath (i.e. the
 *       {@code notifier-dynamodb} module and the AWS SDK v2 Enhanced Client are
 *       included as dependencies), and</li>
 *   <li>no {@link NotificationService} bean has already been registered in the
 *       application context (e.g. by a user-provided bean or by a higher-priority
 *       auto-configuration such as {@link NotifierJpaAutoConfiguration}).</li>
 * </ol>
 *
 * <p>The host application is expected to declare a {@link DynamoDbEnhancedClient} bean;
 * Spring will inject it into the {@link #notificationService(DynamoDbEnhancedClient)}
 * factory method.
 *
 * <p>Registered in
 * {@code META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports}.
 *
 * @see NotifierJpaAutoConfiguration
 * @see NotifierMongoAutoConfiguration
 */
@AutoConfiguration
@ConditionalOnClass(DynamoDbEnhancedClient.class)
@ConditionalOnMissingBean(NotificationService.class)
public class NotifierDynamoAutoConfiguration {

    /**
     * Creates a {@link NotificationService} bean backed by a
     * {@link DynamoNotificationRepository}.
     *
     * @param enhancedClient the {@link DynamoDbEnhancedClient} bean provided by the
     *                       host application; must not be {@code null}
     * @return a fully configured {@link DefaultNotificationService}
     */
    @Bean
    public NotificationService notificationService(DynamoDbEnhancedClient enhancedClient) {
        DynamoNotificationRepository repository = new DynamoNotificationRepository(enhancedClient);
        return new DefaultNotificationService(repository);
    }
}
