# Implementation Plan: Notifier Library

## Overview

Implement the Notifier multi-module Maven library in Java 21 / Spring Boot 4. The plan follows the module dependency order: parent POM → notifier-core → persistence backends (notifier-jpa, notifier-mongo, notifier-dynamodb) → notifier-spring-boot-starter. Each module is built incrementally; property-based tests (jqwik) are added alongside the core implementation; integration tests with Testcontainers/LocalStack follow in later waves.

---

## Tasks

- [x] 1. Scaffold multi-module Maven project structure
  - [x] 1.1 Create parent POM and module skeleton
    - Create the root `pom.xml` with `<groupId>com.notifier</groupId>`, `<version>1.0.0-SNAPSHOT</version>`, Java 21 compiler target, and `<modules>` listing all five sub-modules.
    - Add `<dependencyManagement>` entries for Spring Boot 4 BOM, SLF4J API, jqwik, Mockito, and Testcontainers.
    - Create empty `pom.xml` stubs for `notifier-core`, `notifier-jpa`, `notifier-mongo`, `notifier-dynamodb`, and `notifier-spring-boot-starter`, each inheriting from the parent.
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7_

  - [x] 1.2 Configure notifier-core pom.xml dependencies
    - Declare `slf4j-api` as a compile-scope dependency.
    - Declare `jqwik`, `mockito-core`, and `junit-jupiter` as test-scope dependencies.
    - _Requirements: 1.1, 7.2_

  - [x] 1.3 Configure persistence module and starter pom.xml dependencies
    - In `notifier-jpa/pom.xml`: compile dependency on `notifier-core` and `spring-data-jpa`; test scope Testcontainers PostgreSQL and Flyway.
    - In `notifier-mongo/pom.xml`: compile dependency on `notifier-core` and `spring-data-mongodb`; test scope Testcontainers MongoDB.
    - In `notifier-dynamodb/pom.xml`: compile dependency on `notifier-core` and `aws-sdk-dynamodb-enhanced`; test scope Testcontainers LocalStack.
    - In `notifier-spring-boot-starter/pom.xml`: compile on `notifier-core`; optional dependencies on `notifier-jpa`, `notifier-mongo`, `notifier-dynamodb`; compile on `spring-boot-autoconfigure`; test scope `spring-boot-test`.
    - _Requirements: 1.2, 1.3, 1.4, 1.5_

- [x] 2. Implement notifier-core public API types
  - [x] 2.1 Create core enums and value objects
    - Create `NotificationChannel` enum (`EMAIL`, `SMS`, `PUSH`, `IN_APP`) in `com.notifier.core`.
    - Create `NotificationStatus` enum (`PENDING`, `SENT`, `FAILED`) in `com.notifier.core`.
    - Create `NotificationRequest` as an immutable final class with fields `recipient` (String), `subject` (String), `body` (String), `channel` (NotificationChannel); implement a static builder.
    - Create `NotificationResult` as an immutable final class with fields `notificationId` (String), `status` (NotificationStatus), `sentAt` (Instant); implement a static builder.
    - Ensure NO Spring types appear in any public method signature.
    - _Requirements: 2.1, 2.2, 2.3, 7.1, 7.2_

  - [x] 2.2 Create Notification domain entity and exception types
    - Create `Notification` class with fields `id`, `recipient`, `subject`, `body`, `channel`, `status`, `createdAt`, `updatedAt`; include getters/setters and a builder.
    - Create `InvalidNotificationException extends RuntimeException` with a single `String message` constructor.
    - Create `NotificationPersistenceException extends RuntimeException` with `String message, Throwable cause` constructor.
    - _Requirements: 3.1, 2.4, 2.8_

  - [x] 2.3 Define NotificationService and NotificationRepository interfaces
    - Create `NotificationService` interface with `NotificationResult send(NotificationRequest request)`.
    - Create `NotificationRepository` interface with `Notification save(Notification notification)`.
    - Both interfaces MUST reside in `com.notifier.core` and MUST NOT reference Spring types.
    - _Requirements: 2.1, 3.2, 7.1, 7.2_

- [x] 3. Implement DefaultNotificationService
  - [x] 3.1 Implement validation and send logic in DefaultNotificationService
    - Create `DefaultNotificationService implements NotificationService` in `com.notifier.core`.
    - Constructor accepts a single `NotificationRepository` argument.
    - Validate `recipient`: throw `InvalidNotificationException` if null, empty, or blank, or longer than 320 chars.
    - Validate `subject`: throw `InvalidNotificationException` if null, empty, or blank, or longer than 255 chars.
    - Validate `body`: throw `InvalidNotificationException` if null, empty, or blank, or longer than 10,000 chars.
    - Validate `channel`: throw `InvalidNotificationException` if null.
    - On successful validation, generate a UUID, populate a `Notification` (status=SENT, createdAt=updatedAt=now UTC), call `repository.save(notification)`.
    - On repository exception, log ERROR (recipient, channel, exception message), throw `NotificationPersistenceException(cause)`.
    - On success, log INFO (recipient, channel, notificationId), return `NotificationResult` (SENT, notificationId, sentAt=createdAt).
    - MUST NOT log any portion of the `body` field at any log level.
    - _Requirements: 2.1, 2.4, 2.5, 2.6, 2.7, 2.8, 3.1, 3.7, 4.1, 4.2, 4.3, 4.5_

  - [x] 3.2 Write property test — Property 1: Blank-field inputs rejected before persistence
    - **Property 1: Blank-field inputs are always rejected before persistence**
    - **Validates: Requirements 2.4, 2.5, 2.6**
    - Use jqwik `@Property` (minTries=100). Generate strings that are null / empty / whitespace-only for `recipient`, `subject`, and `body` in turn. Assert `InvalidNotificationException` is thrown and the mock `NotificationRepository` has zero interactions.
    - Tag: `Feature: notifier-library, Property 1: Blank-field inputs are always rejected before persistence`

  - [x] 3.3 Write property test — Property 2: Valid request yields well-formed result
    - **Property 2: Valid request always yields a well-formed result**
    - **Validates: Requirements 2.1, 2.3**
    - Generate valid random strings within bounds (recipient ≤ 320, subject ≤ 255, body ≤ 10,000) and a non-null channel. Assert `notificationId` is non-null, non-empty UUID; `status` is `SENT`; `sentAt` is non-null.
    - Tag: `Feature: notifier-library, Property 2: Valid request always yields a well-formed result`

  - [x] 3.4 Write property test — Property 3: Persistence failure propagates as NotificationPersistenceException
    - **Property 3: Persistence failure always propagates as NotificationPersistenceException**
    - **Validates: Requirements 2.8, 3.3**
    - Generate valid requests; inject a mock repository that always throws a `RuntimeException`. Assert that `send` throws `NotificationPersistenceException` and that `getCause()` equals the injected exception.
    - Tag: `Feature: notifier-library, Property 3: Persistence failure always propagates as NotificationPersistenceException`

  - [x] 3.5 Write property test — Property 4: Persisted record consistent with request and result
    - **Property 4: Persisted record is consistent with the request and result**
    - **Validates: Requirements 3.1, 3.7**
    - Generate valid requests; capture the `Notification` argument passed to the mock repository. Assert `id == result.notificationId`; all request fields match; `status == SENT`; `createdAt` is non-null; `updatedAt == createdAt`; `result.sentAt == createdAt`.
    - Tag: `Feature: notifier-library, Property 4: Persisted record is consistent with the request and result`

  - [x] 3.6 Write property test — Property 5: Success path emits INFO log with required fields
    - **Property 5: Success path always emits an INFO log containing recipient, channel, and notificationId**
    - **Validates: Requirements 4.1**
    - Attach a capturing SLF4J test appender. Generate valid requests. Assert exactly one INFO-level log entry contains `recipient`, `channel` name, and `notificationId`.
    - Tag: `Feature: notifier-library, Property 5: Success path always emits an INFO log containing recipient, channel, and notificationId`

  - [x] 3.7 Write property test — Property 6: Failure path emits ERROR log with required fields
    - **Property 6: Failure path always emits an ERROR log containing recipient, channel, and exception message**
    - **Validates: Requirements 4.2**
    - Inject a failing repository; capture logs. Generate valid requests. Assert at least one ERROR-level entry contains `recipient`, `channel` name, and the exception message string.
    - Tag: `Feature: notifier-library, Property 6: Failure path always emits an ERROR log containing recipient, channel, and exception message`

  - [x] 3.8 Write property test — Property 7: Body never appears in any log entry
    - **Property 7: The body field never appears in any log entry**
    - **Validates: Requirements 4.5**
    - Generate requests with random body values (including values that resemble log patterns). Capture all log entries regardless of level. Assert no captured entry contains the literal body string, for both success and failure paths.
    - Tag: `Feature: notifier-library, Property 7: The body field never appears in any log entry`

- [x] 4. Implement NoOpNotificationService
  - [x] 4.1 Implement NoOpNotificationService
    - Create `NoOpNotificationService implements NotificationService` in `com.notifier.core`.
    - For any input (valid or invalid), log at DEBUG level (without body), skip all persistence, and return a non-null `NotificationResult` with an empty/placeholder `notificationId`, status `SENT`, and `sentAt=now()`.
    - MUST NOT throw any exception.
    - _Requirements: 6.6_

  - [x] 4.2 Write property test — Property 8: No-op service never persists and never throws
    - **Property 8: No-op service never persists and never throws**
    - **Validates: Requirements 6.6**
    - Generate arbitrary inputs including invalid ones (null fields, blank strings). Use `NoOpNotificationService` with no repository. Assert no exception escapes and a non-null result is always returned.
    - Tag: `Feature: notifier-library, Property 8: No-op service never persists and never throws`

- [x] 5. Checkpoint — notifier-core tests
  - Run `mvn test -pl notifier-core` (no external services required). Ensure all unit tests and property tests pass. Ask the user if any questions arise.

- [x] 6. Implement notifier-jpa persistence backend
  - [x] 6.1 Create JPA entity and Flyway migration script
    - Create `JpaNotification` annotated with `@Entity`, `@Table(name="notifications")`, with `@Column` annotations matching the schema: `id` (VARCHAR 36, `@Id`), `recipient` (VARCHAR 512), `subject` (VARCHAR 1024), `body` (TEXT), `channel` (VARCHAR 64), `status` (VARCHAR 64), `created_at` (TIMESTAMP WITH TIME ZONE), `updated_at` (TIMESTAMP WITH TIME ZONE).
    - Create `src/main/resources/db/migration/V1__create_notifications_table.sql` with the exact schema from Requirement 5.1 including the `CHECK` constraint on `status` and the two indexes (`idx_notifications_recipient`, `idx_notifications_created_at`).
    - _Requirements: 5.1, 5.2, 5.6, 5.7_

  - [x] 6.2 Create JpaNotificationMapper and JpaNotificationRepository
    - Create `JpaNotificationMapper` with methods `toEntity(Notification)` and `toDomain(JpaNotification)`.
    - Create `SpringDataJpaNotificationRepository extends JpaRepository<JpaNotification, String>` (internal Spring Data interface).
    - Create `JpaNotificationRepository implements NotificationRepository` delegating to `SpringDataJpaNotificationRepository` via `JpaNotificationMapper`.
    - _Requirements: 3.4_

  - [x] 6.3 Write integration test for JPA backend
    - Use `@SpringBootTest` + Testcontainers PostgreSQL. Start a PostgreSQL container; apply Flyway migration; call `JpaNotificationRepository.save`; query the DB directly and assert the record has correct columns, types, and indexes (`idx_notifications_recipient`, `idx_notifications_created_at`).
    - _Requirements: 5.1, 5.2, 5.3, 5.6, 5.7_

- [x] 7. Implement notifier-mongo persistence backend
  - [x] 7.1 Create MongoDB document class and mapper
    - Create `MongoNotification` annotated with `@Document(collection="notifications")` with `@Field` mappings matching the design document schema (camelCase field names, `_id` for `id`).
    - Create `MongoNotificationMapper` with `toDocument(Notification)` and `toDomain(MongoNotification)`.
    - _Requirements: 3.5_

  - [x] 7.2 Create MongoNotificationRepository
    - Create `SpringDataMongoNotificationRepository extends MongoRepository<MongoNotification, String>` (internal Spring Data interface).
    - Create `MongoNotificationRepository implements NotificationRepository` delegating via mapper.
    - _Requirements: 3.5_

  - [x] 7.3 Write integration test for MongoDB backend
    - Use `@SpringBootTest` + Testcontainers MongoDB. Call `MongoNotificationRepository.save`; read back from the `notifications` collection and assert correct field names and values.
    - _Requirements: 3.5_

- [x] 8. Implement notifier-dynamodb persistence backend
  - [x] 8.1 Create DynamoDB bean POJO and repository
    - Create `DynamoNotification` POJO annotated with `@DynamoDbBean`; annotate the `id` getter with `@DynamoDbPartitionKey`.
    - Map `createdAt` and `updatedAt` as ISO-8601 UTC String attributes.
    - Create `DynamoNotificationRepository implements NotificationRepository` using `DynamoDbEnhancedClient` and `DynamoDbTable<DynamoNotification>` targeting table `notifications`.
    - _Requirements: 3.6_

  - [x] 8.2 Write integration test for DynamoDB backend
    - Use `@SpringBootTest` + Testcontainers LocalStack. Create the `notifications` table via LocalStack; call `DynamoNotificationRepository.save`; read the item back and assert all attribute values.
    - _Requirements: 3.6_

- [x] 9. Checkpoint — persistence module tests
  - Run `mvn test -pl notifier-jpa,notifier-mongo,notifier-dynamodb`. Ensure all persistence integration tests pass. Ask the user if any questions arise.

- [ ] 10. Implement notifier-spring-boot-starter auto-configuration
  - [x] 10.1 Create NotifierProperties configuration-properties class
    - Create `NotifierProperties` annotated with `@ConfigurationProperties(prefix = "notifier")` with `enabled` (boolean, default `true`) and `logBody` (boolean, default `false`) fields.
    - _Requirements: 6.5_

  - [-] 10.2 Create JPA auto-configuration class
    - Create `NotifierJpaAutoConfiguration` annotated with `@AutoConfiguration`, `@ConditionalOnClass(JpaRepository.class)`, `@ConditionalOnMissingBean(NotificationService.class)`.
    - Declare `@Bean NotificationService` that constructs `DefaultNotificationService` with a `JpaNotificationRepository`.
    - _Requirements: 6.1_

  - [-] 10.3 Create MongoDB auto-configuration class
    - Create `NotifierMongoAutoConfiguration` annotated with `@AutoConfiguration`, `@AutoConfigureAfter(NotifierJpaAutoConfiguration.class)`, `@ConditionalOnClass(MongoRepository.class)`, `@ConditionalOnMissingBean(NotificationService.class)`.
    - Declare `@Bean NotificationService` backed by `MongoNotificationRepository`; emit a WARN log if JPA is also on the classpath.
    - _Requirements: 6.2, 6.3_

  - [-] 10.4 Create DynamoDB auto-configuration class
    - Create `NotifierDynamoAutoConfiguration` annotated with `@AutoConfiguration`, `@ConditionalOnClass(DynamoDbEnhancedClient.class)`, `@ConditionalOnMissingBean(NotificationService.class)`.
    - Declare `@Bean NotificationService` backed by `DynamoNotificationRepository`.
    - _Requirements: 6.1_

  - [ ] 10.5 Create no-op and missing-backend auto-configuration classes
    - Create `NotifierNoOpAutoConfiguration` annotated with `@ConditionalOnProperty(name="notifier.enabled", havingValue="false")`. Register `NoOpNotificationService` as the `NotificationService` bean.
    - Create `NotifierMissingBackendAutoConfiguration` that fires when no backend is on the classpath and `notifier.enabled` is not `false`; throw `BeanCreationException` with a descriptive message naming the missing persistence module.
    - _Requirements: 6.4, 6.6, 6.7_

  - [ ] 10.6 Register auto-configuration classes in META-INF imports file
    - Create `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` listing all five auto-configuration class names (one per line).
    - _Requirements: 6.1, 6.2_

  - [ ] 10.7 Set Flyway/Hibernate DDL-auto defaults in JPA auto-configuration
    - In `NotifierJpaAutoConfiguration`, use `@ConditionalOnClass(Flyway.class)` to set `spring.jpa.hibernate.ddl-auto=none` when Flyway is present, and `update` otherwise.
    - Configure Flyway migration location to `classpath:db/migration`.
    - _Requirements: 5.3, 5.4, 5.5_

- [ ] 11. Implement starter integration and smoke tests
  - [ ] 11.1 Write starter auto-configuration integration tests
    - Use `@SpringBootTest` with different classpath compositions to assert:
      - JPA on classpath → JPA-backed `NotificationService` bean registered.
      - Mongo on classpath → Mongo-backed bean registered.
      - Both JPA + Mongo → JPA wins, single WARN log emitted.
      - No persistence module + `notifier.enabled=true` → `BeanCreationException`.
      - No persistence module + `notifier.enabled=false` → context starts, no-op bean injected.
      - Flyway present + JPA → `ddl-auto=none`.
      - Flyway absent + JPA → `ddl-auto=update`.
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.6, 6.7, 5.3, 5.4, 5.5_

  - [ ] 11.2 Write structural / smoke tests
    - Verify `NotificationRepository` is a Java interface via reflection.
    - Verify all public API types (`NotificationService`, `NotificationRequest`, `NotificationResult`, `NotificationChannel`, `InvalidNotificationException`, `NotificationPersistenceException`) reside in package `com.notifier.core`.
    - Verify no Spring framework types appear in `NotificationService` public method signatures.
    - Verify `mvn test` on `notifier-core` passes with no external services running (assert in CI-safe test).
    - _Requirements: 7.1, 7.2, 7.3, 7.5_

- [ ] 12. Final checkpoint — full build
  - Run `mvn test` from the root to execute all modules. Ensure all unit, property-based, and integration tests pass. Ask the user if any questions arise.

---

## Notes

- Tasks marked with `*` are optional and can be skipped for a faster MVP.
- Each task references specific requirements for traceability.
- Checkpoints (Tasks 5, 9, 12) ensure incremental validation at module boundaries.
- Property tests use jqwik with `@Property(tries = 100)` and the tag format `Feature: notifier-library, Property N: <text>`.
- Integration tests use Testcontainers (PostgreSQL for JPA, MongoDB, LocalStack for DynamoDB) and require Docker.
- The `notifier-core` unit and property tests run with no external services (`mvn test -pl notifier-core`).

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1"] },
    { "id": 1, "tasks": ["1.2", "1.3"] },
    { "id": 2, "tasks": ["2.1", "2.2", "2.3"] },
    { "id": 3, "tasks": ["3.1", "4.1"] },
    { "id": 4, "tasks": ["3.2", "3.3", "3.4", "3.5", "3.6", "3.7", "3.8", "4.2"] },
    { "id": 5, "tasks": ["6.1", "7.1", "8.1"] },
    { "id": 6, "tasks": ["6.2", "7.2"] },
    { "id": 7, "tasks": ["6.3", "7.3", "8.2"] },
    { "id": 8, "tasks": ["10.1"] },
    { "id": 9, "tasks": ["10.2", "10.3", "10.4", "10.5"] },
    { "id": 10, "tasks": ["10.6", "10.7"] },
    { "id": 11, "tasks": ["11.1", "11.2"] }
  ]
}
```
