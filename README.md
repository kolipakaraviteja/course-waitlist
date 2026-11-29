# Course Waitlist

A Spring Boot course-registration assessment demonstrating capacity-limited enrollment, prerequisite checks, FIFO waitlisting, automatic promotion after a drop, and in-memory state management.

> **Implementation status:** The domain, service, repository, and unit tests cover the core registration rules. Ten sample learners are loaded at application startup. The HTTP API supports enrollment and drops, but does not yet expose learner creation or a registrations listing.

## Requirements

- Java 17 or later
- Maven (or use the included Maven wrapper)

## Run locally

Start the application:

```bash
./mvnw spring-boot:run
```

The server listens on `http://localhost:8080` by default. Stop it with `Ctrl+C`.

Run the automated tests:

```bash
./mvnw test
```

Create a packaged application JAR:

```bash
./mvnw package
java -jar target/course-waitlist-0.0.1-SNAPSHOT.jar
```

## Current configuration

The application is configured with one course offering:

| Setting | Value |
| --- | --- |
| Course ID | `JAVA-101` |
| Capacity | `2` |
| State storage | In memory |
| Startup learners | `L001` through `L010` |
| Initial prerequisites | Complete for all ten learners |

The course, capacity, and startup learner records are configured in `ApplicationConfig`. The Spring repository bean is a singleton shared by request threads. Learner records are held in a `ConcurrentHashMap`; enrollment and FIFO waitlist changes are coordinated by the service lock. Registration state is lost when the application stops or restarts.

## HTTP API

All routes are under `/api`. The API currently has the following endpoints:

### Enroll a learner

```http
POST /api/learners/{learnerId}/enroll
```

On success, the service returns an enrollment result with a learner ID, status, and message. For example, a successful result has this shape:

```json
{
  "learnerId": "L001",
  "status": "ENROLLED",
  "message": "Enrolled successfully"
}
```

The status values are `ENROLLED`, `WAITLISTED`, `ALREADY_ENROLLED`, `ALREADY_WAITLISTED`, `PREREQUISITE_NOT_MET`, and `LEARNER_NOT_FOUND`.

| HTTP status | Meaning |
| --- | --- |
| `200 OK` | Enrolled or added to the waitlist |
| `404 Not Found` | No learner record exists |
| `409 Conflict` | Learner is already enrolled or waitlisted |
| `422 Unprocessable Entity` | Prerequisites are incomplete |

Example:

```bash
curl -i -X POST http://localhost:8080/api/learners/L001/enroll
```

The first two eligible learners can enroll in a fresh application instance; subsequent eligible learners are waitlisted in FIFO order. A learner ID not in the startup set returns `404`. There is currently no HTTP endpoint to create additional learners.

### Drop an enrollment

```http
DELETE /api/learners/{learnerId}/drop
```

Dropping an enrolled learner returns `200 OK` with `true`. A missing enrollment returns `404 Not Found` with `false`. When a learner is dropped, the service attempts to promote the next eligible waitlisted learner.

```bash
curl -i -X DELETE http://localhost:8080/api/learners/L001/drop
```

There is no registrations-listing endpoint in the current controller.

## Registration rules and design

- The course capacity is fixed in the configured `CourseOffering`.
- Learner records are indexed by ID. Enrolled learner IDs are kept separately from waitlisted IDs.
- The waitlist uses a `LinkedHashSet`, preserving insertion order while preventing duplicate entries.
- A learner must exist and meet prerequisites to enroll.
- Duplicate enrollment and duplicate waitlist requests are rejected.
- Dropping an enrolled learner triggers FIFO promotion. Promotion rechecks learner existence and prerequisites; ineligible entries are removed as they are processed.
- The service synchronizes compound registration, drop, and promotion operations with a shared lock. This protects a single service instance in one JVM, not multiple application instances.
- The learner map is a `ConcurrentHashMap`, so lookups and additions are safe across threads; prerequisite state is volatile so changes are visible across threads.
- SLF4J is used for service-level event and rejection logs.

The main invariants are:

```text
enrolledCount <= courseCapacity
enrolledLearners ∩ waitlistedLearners = ∅
eligible waitlisted learners are considered in FIFO order
```

The main code layers are:

- `controller` — HTTP routing and status-code mapping.
- `service` — enrollment, drop, and waitlist promotion rules.
- `repository` — in-memory learner, enrollment, and waitlist state.
- `domain` — course, learner, and FIFO waitlist models.

## Tests

The JUnit 5 suite covers controller HTTP response mapping with standalone MockMvc, application startup and cross-thread learner visibility, and domain, repository, and service behavior, including FIFO ordering, duplicate prevention, prerequisite validation, promotion, and concurrent enrollment capacity. Run it with `./mvnw test`.

The tests do not currently verify a complete learner-to-HTTP workflow. Learner creation and a registrations listing remain unimplemented; add endpoint tests if those routes are introduced.

## Potential next steps

1. Add a learner-creation mechanism if learners need to be managed without changing startup configuration.
2. Add a registrations endpoint that returns a defined response containing enrolled and waitlisted learners.
3. Add full application integration tests for enrollment, dropping, promotion, and validation.
4. If the application is extended beyond a single process, replace in-memory state and the local synchronization lock with persistent storage and appropriate cross-instance concurrency control.
