# Course Waitlist

A Spring Boot course-registration assessment demonstrating capacity-limited enrollment, prerequisite checks, FIFO waitlisting, automatic promotion after a drop, and in-memory state management.

> **Implementation status:** The domain, service, repository, and tests cover the core registration rules. Five demonstration learners are loaded at application startup. The HTTP API supports enrollment, drops, and course registration listings; it does not expose learner creation.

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

The course, capacity, and demonstration learners are configured in `ApplicationConfig`. Learners `L001` through `L004` have completed prerequisites; `L005` has not. Registration state is held in memory and is lost when the application stops or restarts. The enrolled and waitlisted lists are empty at startup.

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

The application seeds `L001` through `L005`, but does not create learner records through HTTP. For example, `L001` and `L002` can fill the course, after which eligible learners are added to the FIFO waitlist.

### View course registrations

```http
GET /api/courses/{courseId}/registrations
```

The response contains the course ID, capacity, enrolled learner IDs, and waitlisted learner IDs in FIFO order. An unknown course ID returns `404 Not Found`.

```bash
curl -i http://localhost:8080/api/courses/JAVA-101/registrations
```

Example response after enrolling `L001` and `L002` and waitlisting `L003` and `L004`:

```json
{
  "courseId": "JAVA-101",
  "capacity": 2,
  "enrolledLearners": ["L001", "L002"],
  "waitlistedLearners": ["L003", "L004"]
}
```

### Drop an enrollment

```http
DELETE /api/learners/{learnerId}/enroll
```

Dropping an enrolled learner returns `200 OK` with `true`. A missing enrollment returns `404 Not Found` with `false`. When a learner is dropped, the service attempts to promote the next eligible waitlisted learner.

```bash
curl -i -X DELETE http://localhost:8080/api/learners/L001/enroll
```

## Registration rules and design

- The course capacity is fixed in the configured `CourseOffering`.
- Learner records are indexed by ID. Enrolled learner IDs are kept separately from waitlisted IDs.
- The waitlist uses a `LinkedHashSet`, preserving insertion order while preventing duplicate entries.
- A learner must exist and meet prerequisites to enroll.
- Duplicate enrollment and duplicate waitlist requests are rejected.
- Dropping an enrolled learner triggers FIFO promotion. Promotion rechecks learner existence and prerequisites; ineligible entries are removed as they are processed.
- The service synchronizes compound registration, drop, and promotion operations with a shared lock. This protects a single service instance in one JVM, not multiple application instances.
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

The JUnit 5 suite covers controller HTTP response mapping and registration-list serialization with standalone MockMvc, startup learner initialization, repository list snapshots and FIFO ordering, and service behavior including prerequisite validation, promotion, and concurrent enrollment capacity. Run it with `./mvnw test`.

## Potential next steps

1. Add a learner-creation mechanism if learners need to be managed without changing startup configuration.
2. Add full application integration tests for enrollment, dropping, promotion, and validation.
3. If the application is extended beyond a single process, replace in-memory state and the local synchronization lock with persistent storage and appropriate cross-instance concurrency control.
