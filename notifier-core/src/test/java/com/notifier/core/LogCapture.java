package com.notifier.core;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Test helper that attaches a Logback {@link ListAppender} to a given logger
 * so that log entries can be inspected in tests.
 *
 * <p>Usage (JUnit 5):
 * <pre>{@code
 * LogCapture capture = LogCapture.forClass(DefaultNotificationService.class);
 * // ... exercise the class under test ...
 * List<ILoggingEvent> infoLogs = capture.eventsAtLevel(Level.INFO);
 * }</pre>
 */
public final class LogCapture implements AutoCloseable {

    private final Logger logger;
    private final ListAppender<ILoggingEvent> listAppender;

    private LogCapture(Class<?> clazz) {
        this.logger = (Logger) LoggerFactory.getLogger(clazz);
        this.listAppender = new ListAppender<>();
        this.listAppender.start();
        this.logger.addAppender(listAppender);
        this.logger.setLevel(Level.TRACE);
    }

    /** Attach a capturing appender to the logger for the given class. */
    public static LogCapture forClass(Class<?> clazz) {
        return new LogCapture(clazz);
    }

    /** Returns all captured log events regardless of level. */
    public List<ILoggingEvent> allEvents() {
        return listAppender.list;
    }

    /** Returns only the events whose effective level equals {@code level}. */
    public List<ILoggingEvent> eventsAtLevel(Level level) {
        return listAppender.list.stream()
                .filter(e -> e.getLevel().equals(level))
                .toList();
    }

    /** Clears all captured events — useful between property tries. */
    public void clear() {
        listAppender.list.clear();
    }

    /** Detaches the appender and resets the logger level. */
    @Override
    public void close() {
        logger.detachAppender(listAppender);
        listAppender.stop();
    }
}
