package com.notifier.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

/**
 * A no-op implementation of {@link NotificationService} used when
 * {@code notifier.enabled=false}.
 *
 * <p>For <em>any</em> input — valid or invalid, including a {@code null} request:
 * <ul>
 *   <li>Logs at DEBUG level without including the {@code body} field.</li>
 *   <li>Skips all persistence — no {@link NotificationRepository} is involved.</li>
 *   <li>Returns a non-null {@link NotificationResult} with an empty
 *       {@code notificationId}, status {@code SENT}, and {@code sentAt=Instant.now()}.</li>
 *   <li>Never throws any exception under any circumstances.</li>
 * </ul>
 *
 * <p>This class has no Spring dependencies and can be instantiated with {@code new}.
 */
public class NoOpNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NoOpNotificationService.class);

    /**
     * {@inheritDoc}
     *
     * <p>Always returns a non-null result; never throws.
     */
    @Override
    public NotificationResult send(NotificationRequest request) {
        try {
            String channel = resolveChannel(request);
            log.debug("No-op notification service: skipping send for channel={}", channel);
        } catch (Throwable t) {
            // Swallow every possible Throwable — the no-op contract forbids any exception
            log.debug("No-op notification service: skipping send for channel=UNKNOWN");
        }

        return NotificationResult.builder()
                .notificationId("")
                .status(NotificationStatus.SENT)
                .sentAt(Instant.now())
                .build();
    }

    /**
     * Returns the channel name derived from the request, or {@code "UNKNOWN"} if the
     * request or its channel is {@code null}.
     */
    private static String resolveChannel(NotificationRequest request) {
        if (request == null) {
            return "UNKNOWN";
        }
        NotificationChannel channel = request.getChannel();
        return channel != null ? channel.name() : "UNKNOWN";
    }
}
