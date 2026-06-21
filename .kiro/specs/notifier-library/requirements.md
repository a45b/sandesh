# Requirements Document

## Introduction

Notifier is a modular Java library designed to be integrated into Spring Boot 4 applications. It provides a unified notification-sending API that persists notifications to a configurable data store and logs every send operation. The library is distributed as a set of Maven JARs — users include only the modules they need. Phase 1 establishes the core send-and-persist foundation on top of which future capabilities (delivery channels, retry, templates, etc.) will be built.

The library itself has no host application — integrators embed it into their own Spring Boot 4 apps. Notifier is therefore responsible only for its own Spring auto-configuration, schema, and public API surface.

## Glossary

- **Notifier_Core**: The `notifier-core` artifact that defines the public API, domain model, and the `NotificationService` abstraction.
- **Notifier_Starter**: The `notifier-spring-boot-starter` artifact that provides Spring Boot auto-configuration and wires together the selected persistence module.
- **Notifier_JPA**: The `notifier-jpa` artifact that implements persistence via Spring Data JPA, supporting relational databases (PostgreSQL, MySQL).
- **Notifier_Mongo**: The `notifier-mongo` artifact that implements persistence via Spring Data MongoDB.
- **Notifier_DynamoDB**: The `notifier-dynamodb` artifact that implements persistence via AWS SDK DynamoDB.
- **NotificationService**: The primary interface exposed by Notifier_Core through which host applications send notifications.
- **Notification**: The domain object representing a single notification event, including recipient, subject, body, channel, status, and timestamps.
- **NotificationRepository**: The persistence abstraction that each storage module implements.
- **Host_Application**: A Spring Boot 4 application built by the integrating team that includes one or more Notifier artifacts as Maven dependencies.
- **Auto_Configuration**: Spring Boot's mechanism for applying bean definitions automatically when a module is on the classpath.
- **Schema**: The database table or collection structure created or managed by a Notifier persistence module.

## Requirements

### Requirement 1: Modular Maven Artifact Structure

**User Story:** As a library integrator, I want to include only the Notifier modules I need in my Maven POM, so that my application does not carry unnecessary dependencies.

#### Acceptance Criteria

1. THE Notifier_Core SHALL be published as a standalone Maven artifact (`com.notifier:notifier-core`) with no mandatory compile-scope dependency on any persistence technology.
2. THE Notifier_JPA SHALL be published as a separate Maven artifact (`com.notifier:notifier-jpa`) with a compile-scope dependency on Notifier_Core and Spring Data JPA.
3. THE Notifier_Mongo SHALL be published as a separate Maven artifact (`com.notifier:notifier-mongo`) with a compile-scope dependency on Notifier_Core and Spring Data MongoDB.
4. THE Notifier_DynamoDB SHALL be published as a separate Maven artifact (`com.notifier:notifier-dynamodb`) with a compile-scope dependency on Notifier_Core and the AWS SDK DynamoDB client.
5. THE Notifier_Starter SHALL be published as a separate Maven artifact (`com.notifier:notifier-spring-boot-starter`) that provides Spring Boot Auto_Configuration and declares Notifier_JPA, Notifier_Mongo, and Notifier_DynamoDB as Maven optional dependencies (`<optional>true</optional>`) so that they are not transitively pulled into the Host_Application.
6. ALL Notifier artifacts SHALL be compiled targeting Java 21 and built with Maven.
7. ALL Notifier artifacts SHALL share a common parent POM that declares a consistent `<version>` so that mismatched artifact versions cannot be assembled into a deployment.

---

### Requirement 2: Public Send API

**User Story:** As a Host_Application developer, I want a single, simple method to send a notification, so that I can trigger notification delivery without knowing the underlying storage or transport details.

#### Acceptance Criteria

1. THE NotificationService SHALL expose a `send(NotificationRequest request)` method that accepts a `NotificationRequest` value object and returns a `NotificationResult` value object.
2. THE Notifier_Core SHALL define `NotificationRequest` with at minimum the following fields: `recipient` (non-null String, max 320 characters, aligned with RFC 5321 email maximum), `subject` (non-null String, max 255 characters), `body` (non-null String, max 10,000 characters), and `channel` (non-null enum value from `NotificationChannel`).
3. THE Notifier_Core SHALL define `NotificationResult` containing at minimum: a generated `notificationId` (String UUID), `status` (enum with values `SENT` or `FAILED`), and `sentAt` (Instant).
4. WHEN `NotificationRequest.recipient` is null, empty, or contains only whitespace characters, THE NotificationService SHALL throw an `InvalidNotificationException` before attempting persistence.
5. WHEN `NotificationRequest.subject` is null, empty, or contains only whitespace characters, THE NotificationService SHALL throw an `InvalidNotificationException` before attempting persistence.
6. WHEN `NotificationRequest.body` is null, empty, or contains only whitespace characters, THE NotificationService SHALL throw an `InvalidNotificationException` before attempting persistence.
7. WHEN `NotificationRequest.channel` is null, THE NotificationService SHALL throw an `InvalidNotificationException` before attempting persistence.
8. IF persistence fails after validation succeeds, THEN THE NotificationService SHALL return a `NotificationResult` with `status` set to `FAILED` and propagate a `NotificationPersistenceException` wrapping the underlying cause.

---

### Requirement 3: Notification Persistence

**User Story:** As a Host_Application developer, I want every sent notification to be persisted to my configured data store, so that I have a durable audit trail of all notifications.

#### Acceptance Criteria

1. WHEN `NotificationService.send` is called with a valid `NotificationRequest`, THE NotificationRepository SHALL persist a Notification record — and only when `send` is explicitly called — containing: a generated UUID as `id`, `recipient`, `subject`, `body`, `channel`, `status` set to `SENT`, `createdAt` (UTC Instant, set to the instant the record is first saved), and `updatedAt` (UTC Instant, set to the same instant as `createdAt` on initial creation).
2. THE Notifier_Core SHALL define the `NotificationRepository` as a Java interface so that each storage module provides its own implementation.
3. IF persistence fails, THEN THE NotificationService SHALL propagate a `NotificationPersistenceException` wrapping the underlying cause to the caller.
4. THE Notifier_JPA SHALL map the Notification domain object to a relational table named `notifications` using the schema defined in Requirement 5.
5. THE Notifier_Mongo SHALL map the Notification domain object to a MongoDB collection named `notifications`.
6. THE Notifier_DynamoDB SHALL map the Notification domain object to a DynamoDB table named `notifications` using `id` (String) as the partition key.
7. WHEN `NotificationService.send` completes successfully, THE NotificationService SHALL return a `NotificationResult` whose `notificationId` matches the `id` of the persisted Notification record and whose `sentAt` maps to the persisted record's `createdAt`.

---

### Requirement 4: Notification Logging

**User Story:** As a Host_Application developer, I want every send attempt to be logged, so that I can trace notification activity in application logs without querying the database.

#### Acceptance Criteria

1. WHEN `NotificationService.send` is called and completes successfully, THE NotificationService SHALL emit a log entry at INFO level containing the `recipient`, `channel`, and generated `notificationId` before returning the result.
2. WHEN `NotificationService.send` throws any exception, THE NotificationService SHALL emit a log entry at ERROR level containing the `recipient`, `channel`, the exception message, and the `notificationId` if one was generated before the exception occurred.
3. THE NotificationService SHALL use SLF4J for all logging so that the Host_Application controls the underlying logging implementation.
4. IF SLF4J is not available on the classpath, THEN THE Notifier_Starter SHALL fail the application context startup with an error message indicating that SLF4J is a required dependency.
5. THE NotificationService SHALL NOT log any portion of the `body` field at any log level to avoid inadvertent exposure of sensitive content.

---

### Requirement 5: Relational Database Schema (JPA)

**User Story:** As a Host_Application developer using a relational database, I want Notifier_JPA to define a clear schema, so that I can review and version-control the table structure as part of my database migration strategy.

#### Acceptance Criteria

1. THE Notifier_JPA SHALL provide a schema definition for a `notifications` table with the following columns: `id` (VARCHAR(36), primary key), `recipient` (VARCHAR(512), not null), `subject` (VARCHAR(1024), not null), `body` (TEXT, not null), `channel` (VARCHAR(64), not null), `status` (VARCHAR(64), not null, constrained to values `PENDING`, `SENT`, or `FAILED`), `created_at` (TIMESTAMP WITH TIME ZONE, not null, set once on insert), `updated_at` (TIMESTAMP WITH TIME ZONE, not null, updated on every write).
2. THE Notifier_JPA SHALL provide the schema as a Flyway-compatible SQL migration script (`V1__create_notifications_table.sql`) included in the artifact's resources.
3. WHERE the Host_Application has Flyway on the classpath, THE Notifier_JPA SHALL configure its migration script location as `classpath:db/migration` so that Flyway automatically detects and applies the script.
4. WHERE the Host_Application does not use Flyway, THE Notifier_JPA SHALL default `spring.jpa.hibernate.ddl-auto` to `update` to allow Hibernate to manage the schema automatically.
5. WHERE the Host_Application has both Flyway and Hibernate on the classpath, THE Notifier_JPA SHALL apply only the Flyway migration and SHALL set `spring.jpa.hibernate.ddl-auto` to `none` to prevent Hibernate DDL conflicts.
6. THE Notifier_JPA SHALL create an index on the `recipient` column of the `notifications` table to support efficient recipient-based queries in future phases.
7. THE Notifier_JPA SHALL create an index on the `created_at` column of the `notifications` table to support efficient time-range queries in future phases.

---

### Requirement 6: Spring Boot Auto-Configuration

**User Story:** As a Host_Application developer, I want Notifier to configure itself automatically when I add it to my Spring Boot project, so that I don't need to write boilerplate bean definitions.

#### Acceptance Criteria

1. WHEN Notifier_JPA is on the classpath and no `NotificationService` bean is already registered in the Host_Application context, THE Notifier_Starter SHALL auto-configure a `NotificationService` bean backed by the JPA `NotificationRepository` implementation without requiring explicit `@Bean` declarations in the Host_Application.
2. WHEN Notifier_Mongo is on the classpath and no `NotificationService` bean is already registered in the Host_Application context, THE Notifier_Starter SHALL auto-configure a `NotificationService` bean backed by the MongoDB `NotificationRepository` implementation without requiring explicit `@Bean` declarations in the Host_Application.
3. WHEN both Notifier_JPA and Notifier_Mongo are on the classpath simultaneously, THE Notifier_Starter SHALL register only the JPA-backed `NotificationService` bean, skip registration of the MongoDB-backed bean, and emit a single WARN-level log message indicating that Notifier_JPA takes precedence over Notifier_Mongo.
4. IF no Notifier persistence module is on the classpath AND `notifier.enabled` is not set to `false`, THEN THE Notifier_Starter SHALL fail the application context startup with a `BeanCreationException` whose message states that a Notifier persistence module (Notifier_JPA or Notifier_Mongo) is required.
5. THE Notifier_Starter SHALL expose configuration properties under the `notifier` namespace, including at minimum `notifier.enabled` (boolean, default `true`) and `notifier.log-body` (boolean, default `false`), readable from `application.properties` or `application.yml` in the Host_Application.
6. WHERE `notifier.enabled` is set to `false`, THE Notifier_Starter SHALL register a no-op `NotificationService` implementation that logs each invocation at DEBUG level, does not persist any data, and returns an empty result to the caller without throwing an exception.
7. IF no Notifier persistence module is on the classpath AND `notifier.enabled` is set to `false`, THEN THE Notifier_Starter SHALL register the no-op `NotificationService` implementation and complete application context startup successfully without throwing a `BeanCreationException`.

---

### Requirement 7: Integration Contract for Host Applications

**User Story:** As a Host_Application developer, I want a clear integration contract, so that I can embed Notifier correctly with minimal trial-and-error.

#### Acceptance Criteria

1. THE Notifier_Core SHALL export all public API types (`NotificationService`, `NotificationRequest`, `NotificationResult`, `NotificationChannel`, `InvalidNotificationException`, `NotificationPersistenceException`) under the package `com.notifier.core`.
2. THE Notifier_Core SHALL NOT use any Spring framework types as method parameter types, return types, or type bounds in its public API so that the core library remains usable outside of a Spring context.
3. WHEN a Host_Application declares `notifier-spring-boot-starter` and exactly one persistence module as Maven dependencies, THE Notifier_Starter SHALL produce a single non-null, fully configured `NotificationService` bean injectable via `@Autowired` or constructor injection without requiring any additional programmatic setup.
4. IF a Host_Application declares `notifier-spring-boot-starter` with no persistence module, or with more than one persistence module and no conflict-resolution property set, THEN THE Notifier_Starter SHALL emit a descriptive error at context startup time identifying the misconfiguration.
5. THE Notifier_Core SHALL be compilable and its unit tests runnable with `mvn test` without any running database or external service.
