package com.notifier.starter;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the Notifier library, bound from the {@code notifier.*}
 * namespace in {@code application.properties} or {@code application.yml}.
 *
 * <p>Example usage in application.properties:
 * <pre>
 * notifier.enabled=true
 * notifier.log-body=false
 * </pre>
 */
@ConfigurationProperties(prefix = "notifier")
public class NotifierProperties {

    /**
     * Whether the Notifier library is enabled.
     * When set to {@code false}, a no-op {@code NotificationService} is registered
     * that logs each invocation at DEBUG level and returns an empty result without
     * persisting any data.
     * Defaults to {@code true}.
     */
    private boolean enabled = true;

    /**
     * Whether to include the notification body in log output.
     * Defaults to {@code false} to avoid inadvertent exposure of sensitive content.
     */
    private boolean logBody = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isLogBody() {
        return logBody;
    }

    public void setLogBody(boolean logBody) {
        this.logBody = logBody;
    }
}
