# Design Document: Notifier Library

## Overview

Notifier is a multi-module Java library that provides a unified, persistence-agnostic notification-sending API for Spring Boot 4 applications. Integrators pull in only the modules they need; the starter wires everything together automatically via Spring Boot auto-configuration.

**Phase 1 scope:** send API, persistence (JPA / MongoDB / DynamoDB), and structured logging. No delivery transport, retry logic, or templates are in scope.

**Key design principles:**
- The public API (`notifier-core`) is Spring-free and usable in any Java 21 context.
- Each persistence backend lives in its own artifact; the host application carries only the one it chooses.
- The starter provides zero-boilerplate auto-configuration with sensible defaults and clear error messages when misconfigured.
- SLF4J is the logging facade; the host application owns the logging implementation.

---

## Architecture

### Module Dependency Graph

```mermaid
graph TD
    HC[Host Application] -->|optional| Starter[notifier-spring-boot-starter]
    HC -->|compile| Core[notifier-core]

    Starter -->|optional| JPA[notifier-jpa]
    Starter -->|optional| Mongo[notifier-mongo]
    Starter -->|optional| Dynamo[notifier-dynamodb]

    JPA -->|compile| Core
    JPA -->|compile| SpringDataJPA[Spring Data JPA]

    Mongo -->|compile| Core
    Mongo -->|compile| SpringDataMongo[Spring Data MongoDB]

    Dynamo -->|compile| Core
    Dynamo -->|compile| AWSSDK[AWS SDK DynamoDB]

    Core -->|compile| SLF4J[SLF4J API]
```

### Maven Module Layout

```
notifier/                        (parent POM — manages versions)
├── notifier-core/               (public API + domain model)
├── notifier-jpa/                (JPA persistence backend)
├── notifier-mongo/              (MongoDB persistence backend)
├── notifier-dynamodb/           (DynamoDB persistence backend)
└── notifier-spring-boot-starter/ (auto-configuration)
```

All modules share `<parent>com.notifier:notifier-parent</parent>`, which centralises the group ID, version, Java 21 compiler target, and dependency management.

### Request Lifecycle

```mermaid
sequenceDiagram
    participant HA as Host Application
    participant NS as NotificationService
    participant V as Validator
    participant R as NotificationRepository
    participant L as Logger (SLF4J)

    HA->>NS: send(NotificationRequest)
    NS->>V: validate(request)
    alt validation fails
        V-->>NS: throws InvalidNotificationException
        NS->>L: ERROR log (recipient, channel, exception)
        NS-->>HA: throws InvalidNotificationException
    end
    NS->>R: save(notification)
    alt persistence fails
        R-->>NS: throws DataAccessException
        NS->>L: ERROR log (recipient, channel, exception, notificationId if available)
        NS-->>HA: throws NotificationPersistenceException(cause)
    end
    NS->>L: INFO log (recipient, channel, notificationId)
    NS-->>HA: NotificationResult(SENT)
```

---

## Components and Interfaces

### notifier-core

#### `NotificationService` (interface)

```java
package com.notifier.core;

public interface NotificationService {
    NotificationResult send(NotificationRequest request);
}
```

#### `NotificationRequest` (immutable value object)

```java
package com.notifier.core;

public final class NotificationRequest {
    private final String recipient;   // non-null, 1–320 chars
    private final String subject;     // non-null, 1–255 chars
    private final String body;        // non-null, 1–10,000 chars
    private final NotificationChannel channel; // non-null enum
    // builder + getters
}
```

#### `NotificationResult` (immutable value object)

```java
package com.notifier.core;

public final class NotificationResult {
    private final String notificationId;  // UUID string
    private final NotificationStatus status; // SENT | FAILED
    private final Instant sentAt;
    // builder + getters
}
```

#### `NotificationChannel` (enum)

```java
package com.notifier.core;

public enum NotificationChannel {
    EMAIL, SMS, PUSH, IN_APP
}
```

#### `NotificationStatus` (enum)

```java
package com.notifier.core;

public enum NotificationStatus {
    PENDING, SENT, FAILED
}
```

#### `NotificationRepository` (interface)

```java
package com.notifier.core;

public interface NotificationRepository {
    Notification save(Notification notification);
}
```

#### `Notification` (domain entity)

```java
package com.notifier.core;

public class Notification {
    private String id;            // UUID
    private String recipient;
    private String subject;
    private String body;
    private NotificationChannel channel;
    private NotificationStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    // getters + setters / builder
}
```

#### `InvalidNotificationException` (unchecked)

```java
package com.notifier.core;

public class InvalidNotificationException extends RuntimeException {
    public InvalidNotificationException(String message) { super(message); }
}
```

#### `NotificationPersistenceException` (unchecked)

```java
package com.notifier.core;

public class NotificationPersistenceException extends RuntimeException {
    public NotificationPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

#### `DefaultNotificationService` (core implementation)

Implements `NotificationService`. Performs validation, generates UUID, invokes `NotificationRepository`, logs via SLF4J. Has no Spring dependencies — it can be instantiated with `new`.

```java
package com.notifier.core;

public class DefaultNotificationService implements NotificationService {
    private final NotificationRepository repository;
    private final Logger log = LoggerFactory.getLogger(DefaultNotificationService.class);

    public DefaultNotificationService(NotificationRepository repository) { ... }

    @Override
    public NotificationResult send(NotificationRequest request) { ... }
}
```

#### `NoOpNotificationService` (core implementation)

Used when `notifier.enabled=false`. Logs at DEBUG, skips persistence, returns an empty result without throwing.

---

### notifier-jpa

- `JpaNotification` — `@Entity` mapping the `notifications` table with `@Column` annotations that respect the schema in Requirement 5.
- `JpaNotificationRepository` — extends `JpaRepository<JpaNotification, String>` and implements `NotificationRepository` via delegation.
- `JpaNotificationMapper` — converts between `Notification` domain object and `JpaNotification`.
- Resources: `src/main/resources/db/migration/V1__create_notifications_table.sql`

### notifier-mongo

- `MongoNotification` — `@Document(collection = "notifications")` with `@Field` mapping.
- `MongoNotificationRepository` — extends `MongoRepository<MongoNotification, String>` and implements `NotificationRepository`.
- `MongoNotificationMapper` — converts between domain and document types.

### notifier-dynamodb

- `DynamoNotification` — POJO annotated with AWS SDK Enhanced Client `@DynamoDbBean`, `@DynamoDbPartitionKey` on `id`.
- `DynamoNotificationRepository` — uses `DynamoDbEnhancedClient` and implements `NotificationRepository`.
- Table name: `notifications`; partition key: `id` (String).

### notifier-spring-boot-starter

Auto-configuration classes, conditioned on classpath presence of persistence modules:

| Class | Condition |
|---|---|
| `NotifierJpaAutoConfiguration` | `@ConditionalOnClass(JpaRepository.class)` + `@ConditionalOnMissingBean(NotificationService.class)` |
| `NotifierMongoAutoConfiguration` | `@ConditionalOnClass(MongoRepository.class)` + `@ConditionalOnMissingBean(NotificationService.class)` |
| `NotifierDynamoAutoConfiguration` | `@ConditionalOnClass(DynamoDbEnhancedClient.class)` + `@ConditionalOnMissingBean(NotificationService.class)` |
| `NotifierNoOpAutoConfiguration` | `@ConditionalOnProperty(name="notifier.enabled", havingValue="false")` |
| `NotifierMissingBackendAutoConfiguration` | Detects no backend, fails fast |

`NotifierProperties` binds the `notifier.*` namespace:

```java
@ConfigurationProperties(prefix = "notifier")
public class NotifierProperties {
    private boolean enabled = true;
    private boolean logBody = false;
    // getters + setters
}
```

Registered via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (Spring Boot 3+ / Boot 4 mechanism).

**JPA-over-Mongo precedence:** `NotifierJpaAutoConfiguration` is ordered before `NotifierMongoAutoConfiguration` using `@AutoConfigureBefore` / `@AutoConfigureAfter`. When JPA is registered first, the `@ConditionalOnMissingBean(NotificationService.class)` guard on `NotifierMongoAutoConfiguration` prevents the Mongo bean from being created. A single WARN log is emitted.

---

## Data Models

### Relational Schema (JPA — `V1__create_notifications_table.sql`)

```sql
CREATE TABLE notifications (
    id          VARCHAR(36)                  NOT NULL,
    recipient   VARCHAR(512)                 NOT NULL,
    subject     VARCHAR(1024)                NOT NULL,
    body        TEXT                         NOT NULL,
    channel     VARCHAR(64)                  NOT NULL,
    status      VARCHAR(64)                  NOT NULL
                    CHECK (status IN ('PENDING','SENT','FAILED')),
    created_at  TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT pk_notifications PRIMARY KEY (id)
);

CREATE INDEX idx_notifications_recipient  ON notifications (recipient);
CREATE INDEX idx_notifications_created_at ON notifications (created_at);
```

Flyway migration path: `classpath:db/migration/V1__create_notifications_table.sql`

When Flyway is detected: `spring.jpa.hibernate.ddl-auto=none`
When Flyway is absent: `spring.jpa.hibernate.ddl-auto=update`

### MongoDB Document

Collection: `notifications`

```json
{
  "_id": "<UUID string>",
  "recipient": "...",
  "subject": "...",
  "body": "...",
  "channel": "EMAIL",
  "status": "SENT",
  "createdAt": "<ISO-8601 UTC>",
  "updatedAt": "<ISO-8601 UTC>"
}
```

### DynamoDB Item

Table: `notifications` — partition key: `id` (String)

| Attribute | Type | Notes |
|---|---|---|
| `id` | String (S) | Partition key, UUID |
| `recipient` | String (S) | |
| `subject` | String (S) | |
| `body` | String (S) | |
| `channel` | String (S) | Enum name |
| `status` | String (S) | Enum name |
| `createdAt` | String (S) | ISO-8601 UTC |
| `updatedAt` | String (S) | ISO-8601 UTC |

---

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Consolidation Notes

Before listing the properties, the following prework analysis led to consolidation decisions:

- Requirements 2.4, 2.5, 2.6 (null/blank validation for each field) are structurally identical — they are consolidated into a single validation property covering all blank-field variants.
- Requirements 2.8 and 3.3 both describe "persistence failure → NotificationPersistenceException" — they are the same property, kept as one.
- Requirement 3.7 (result ID matches persisted ID) and Requirement 3.1 (all fields persisted correctly) can be expressed as a single round-trip/consistency property.
- Requirements 4.1 and 4.2 (log contents on success/failure) become separate properties because the success and error paths have different required log fields.
- Requirement 4.5 (body not logged) is a universal property across all inputs.
- Requirement 6.6 (no-op when disabled) is a universal property.

### Property 1: Blank-field inputs are always rejected before persistence

*For any* `NotificationRequest` where at least one of `recipient`, `subject`, or `body` is null, empty, or composed entirely of whitespace characters, `NotificationService.send` SHALL throw `InvalidNotificationException` and SHALL NOT invoke the `NotificationRepository`.

**Validates: Requirements 2.4, 2.5, 2.6**

### Property 2: Valid request always yields a well-formed result

*For any* `NotificationRequest` with a non-blank recipient (≤ 320 chars), non-blank subject (≤ 255 chars), non-blank body (≤ 10,000 chars), and a non-null channel, `NotificationService.send` SHALL return a `NotificationResult` whose `notificationId` is a non-null, non-empty UUID string, whose `status` is `SENT`, and whose `sentAt` is a non-null `Instant`.

**Validates: Requirements 2.1, 2.3**

### Property 3: Persistence failure always propagates as NotificationPersistenceException

*For any* valid `NotificationRequest`, when the `NotificationRepository.save` call throws any exception, `NotificationService.send` SHALL propagate a `NotificationPersistenceException` that wraps the original cause.

**Validates: Requirements 2.8, 3.3**

### Property 4: Persisted record is consistent with the request and result

*For any* valid `NotificationRequest`, after `NotificationService.send` completes successfully, the `Notification` record captured by the repository SHALL satisfy: `id` equals `result.notificationId`; `recipient`, `subject`, `body`, and `channel` equal the corresponding request fields; `status` equals `SENT`; `createdAt` is non-null; `updatedAt` equals `createdAt`; and `result.sentAt` equals the persisted `createdAt`.

**Validates: Requirements 3.1, 3.7**

### Property 5: Success path always emits an INFO log containing recipient, channel, and notificationId

*For any* valid `NotificationRequest` that completes successfully, the SLF4J logger used by `NotificationService` SHALL emit exactly one INFO-level message that contains the `recipient` value, the `channel` name, and the generated `notificationId`.

**Validates: Requirements 4.1**

### Property 6: Failure path always emits an ERROR log containing recipient, channel, and exception message

*For any* valid `NotificationRequest` where the repository throws an exception, the SLF4J logger SHALL emit an ERROR-level message that contains the `recipient` value, the `channel` name, and the exception's message string.

**Validates: Requirements 4.2**

### Property 7: The body field never appears in any log entry

*For any* `NotificationRequest` with a non-empty `body`, regardless of whether `send` succeeds or fails, no log entry emitted by `NotificationService` at any level SHALL contain the literal value of the `body` field.

**Validates: Requirements 4.5**

### Property 8: No-op service never persists and never throws

*For any* input passed to the no-op `NotificationService` (active when `notifier.enabled=false`), the service SHALL NOT invoke `NotificationRepository`, SHALL NOT throw any exception, and SHALL return a non-null result to the caller.

**Validates: Requirements 6.6**

---

## Error Handling

| Scenario | Behaviour |
|---|---|
| Null / blank `recipient` | `InvalidNotificationException` thrown, no persistence attempted |
| Null / blank `subject` | `InvalidNotificationException` thrown, no persistence attempted |
| Null / blank `body` | `InvalidNotificationException` thrown, no persistence attempted |
| Null `channel` | `InvalidNotificationException` thrown, no persistence attempted |
| Field length exceeded | `InvalidNotificationException` thrown with a message naming the field and its limit |
| Repository throws | `NotificationPersistenceException` wrapping the cause is thrown |
| SLF4J absent at startup | Auto-configuration fails with a clear error message (startup guard) |
| No persistence module at startup (enabled=true) | `BeanCreationException` at context refresh, message names the missing module |
| Both JPA and Mongo on classpath | JPA takes precedence; single WARN log emitted; Mongo bean skipped |
| `notifier.enabled=false` | No-op service registered; no persistence; DEBUG log per call; no exception |

All exceptions are unchecked (`RuntimeException` subtypes) to keep caller code uncluttered while still distinguishing validation failures from infrastructure failures.

---

## Testing Strategy

### Unit tests (`notifier-core`) — no database required

These tests cover `DefaultNotificationService` and input validation using a mock `NotificationRepository` (e.g., Mockito). They must run with `mvn test` on `notifier-core` alone, with no running database or external service.

**Example-based tests:**
- Successful send with a minimal valid request.
- Null `channel` triggers `InvalidNotificationException`.
- Repository returning normally produces `SENT` result.
- Configuration property binding for `NotifierProperties`.

**Property-based tests** (using [jqwik](https://jqwik.net/) — a JUnit 5 compatible PBT library for Java):

Each property test is configured to run a minimum of 100 tries.

Tag format: `Feature: notifier-library, Property {N}: {property_text}`

| Correctness Property | Test description |
|---|---|
| (1) Blank-field rejection | Generate strings that are null / empty / whitespace-only for recipient, subject, body (each in turn); assert `InvalidNotificationException` is thrown and repository mock has zero interactions |
| (2) Well-formed result | Generate valid random strings within bounds for each field; assert result has non-null UUID notificationId, status `SENT`, non-null sentAt |
| (3) Persistence failure propagation | Generate valid requests; inject a mock repository that always throws; assert `NotificationPersistenceException` with correct cause |
| (4) Persistence round-trip | Generate valid requests; capture the `Notification` passed to the mock repository; assert all field mappings and timestamp consistency |
| (5) INFO log contains required fields | Generate valid requests; use a capturing log appender; assert INFO entry contains recipient, channel, notificationId |
| (6) ERROR log contains required fields | Generate valid requests with injected repository failure; assert ERROR entry contains recipient, channel, exception message |
| (7) Body never logged | Generate requests with random body values (including values that resemble log patterns); assert no captured log entry at any level contains the body string |
| (8) No-op never persists | Generate arbitrary inputs (including invalid ones); use no-op service; assert repository has zero interactions and no exception escapes |

### Integration tests

These tests require a running backing store (test containers or localstack) and verify wiring:

- `notifier-jpa`: Flyway migration applies correctly; record lands in `notifications` table with correct schema; indexes exist.
- `notifier-mongo`: Record lands in `notifications` collection with correct field names.
- `notifier-dynamodb`: Record lands in `notifications` table with `id` as partition key.
- `notifier-spring-boot-starter`:
  - JPA on classpath → JPA-backed bean injected.
  - Mongo on classpath → Mongo-backed bean injected.
  - Both JPA + Mongo on classpath → JPA wins, WARN logged.
  - No persistence module + `notifier.enabled=true` → `BeanCreationException`.
  - No persistence module + `notifier.enabled=false` → context starts, no-op bean injected.
  - Flyway present + JPA → `ddl-auto=none`; Flyway absent → `ddl-auto=update`.

### Smoke / structural tests

- Verify `NotificationRepository` is a `java.lang.reflect.Modifier.isInterface` check (can be a compile-time test).
- Verify public API types reside in `com.notifier.core` package.
- Verify no Spring types appear in `NotificationService` public method signatures.
- Verify `mvn test` passes on `notifier-core` with no external services running.
