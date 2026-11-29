# AI Assistance Disclosure

**Project:** Course Waitlist Assessment  
**Purpose:** Record how AI tools were used, the design decisions made, and the current verification status.

AI assistance was used during requirement analysis, design comparison, code review, Spring Boot integration, and test review. This log records the decisions, assistance, generated implementation areas, and current snapshot limitations. The project owner remains responsible for final review and acceptance; this log does not imply that every suggested feature is complete.

## 1. Design exploration

### Requests and requirements discussed

The initial request was to analyze the course-registration requirements before generating code, identify business and functional requirements, edge cases, and inconsistencies, and then compare two FIFO waitlist implementation approaches. The comparison specifically considered `ArrayDeque` and `LinkedList`, including duplicate prevention, removal, concurrency, and complexity trade-offs.

The proposed design was also reviewed without generating implementation code:

- One course offering with fixed capacity.
- Unique enrolled learners and a FIFO waitlist.
- Prerequisite validation and duplicate-enrollment prevention.
- Drop handling with automatic waitlist promotion.
- In-memory storage.
- Concurrent requests must preserve enrollment invariants.
- A controller/service/repository architecture, with a `HashSet` for enrolled IDs, an `ArrayDeque` for the waitlist, a `HashMap` for learner records, and a shared synchronization lock.
- Evaluate data-structure suitability, complexity, redundant collections, duplicate handling, concurrency guarantees, invariants, and alternatives.

Follow-up requests asked for step-by-step help with the assessment and implementation, and confirmed this business rule: if a waitlisted learner's prerequisites become incomplete, the learner remains on the waitlist until promotion processing revalidates eligibility.

### Decisions adopted

| Concern | Decision |
| --- | --- |
| API layer | Spring REST controller |
| Business logic | `CourseRegistrationService` in the design notes; implemented class is `RegistrationService` |
| State management | In-memory repository |
| Learner directory | `HashMap` |
| Enrolled learners | `HashSet` |
| Waitlist | `LinkedHashSet`, encapsulated by `Waitlist`, for FIFO order and duplicate prevention |
| Course capacity | Immutable |
| Synchronization | Shared service-level lock for compound registration, drop, and promotion operations in this single-JVM design |
| Logging | SLF4J |
| Tests | JUnit 5 |

The adopted state model keeps enrollment and waitlist membership in separate collections and derives registration status from those collections. Prerequisites are revalidated at promotion time. A shared lock is intended to protect the compound state changes; it does not provide coordination across multiple application instances.

The core invariants are:

```text
enrolledCount <= capacity
enrolled ∩ waitlisted = ∅
FIFO ordering is preserved among eligible waitlisted learners
```

## 2. Code review and test guidance

The implementation review covered `RegistrationService`, `RegistrationRepository`, `InMemoryRegistrationRepository`, and their tests. The review request was to identify missing tests and possible defects without modifying code, followed by a request to accelerate and complete the integration.

AI assistance reviewed coverage for enrollment, waitlisting, duplicate requests, missing learners, repeated drops, FIFO promotion, and prerequisite changes. It suggested:

- Distinguishing log messages for missing learner records and incomplete prerequisites.
- Validating learner IDs at both the service and repository boundaries.

The current code contains distinct log messages for these cases and repository-side blank learner ID validation. The design and test review also emphasized checking that promotion skips waitlisted learners who are no longer eligible.

## 3. Spring Boot integration

After the project ZIP was provided, AI assistance was used to inspect the project and help with the Spring Boot integration. The current project snapshot includes:

- The `spring-boot-starter-web` dependency.
- The `spring-boot-starter-validation` dependency.
- Spring configuration for one in-memory course offering (`JAVA-101`, capacity `2`), the repository, and the registration service.
- Ten startup learner records (`L001` through `L010`), initialized with prerequisites complete.
- `POST /api/learners/{learnerId}/enroll` and `DELETE /api/learners/{learnerId}/drop` endpoints.
- An API exception handler.
- In-memory learner, enrollment, and waitlist state. The learner map uses `ConcurrentHashMap`, and the mutable prerequisite flag is `volatile` for cross-thread visibility.

The intended design documents the limitation that data resets on restart and that the service-level lock only coordinates one service instance in one JVM.

In a later pass, AI assistance was used to create `README.md` with setup and test instructions, endpoint behavior, design notes, and explicit limitations. In subsequent implementation passes, AI assistance was used to seed ten learners in the Spring repository bean, make the learner map concurrent, test startup seeding and cross-thread lookup visibility, and add standalone MockMvc tests for controller response mapping. The README was updated to reflect these changes.

### Current-snapshot qualification

The current controller exposes enrollment and drop endpoints only. There is no learner-creation endpoint or registrations-listing endpoint. A prior snapshot had a registrations query placeholder, but it is no longer present in the current controller. The README describes the current routes and remaining API gaps; it does not claim these missing routes are implemented.

## 4. Verification status

- Ran `./mvnw -q test` in the current environment; it completed successfully.
- Ran `./mvnw -q package` while reviewing the documented build command; it completed successfully.
- After adding startup seeding and controller tests, ran `./mvnw -q test`; it completed successfully.
- Surefire reports show **44 tests, 0 failures, 0 errors, and 0 skipped** across the application-context, controller, domain, repository, and service test suites.
- The project declares Java 17 in `pom.xml`; the test run used Java 21.
- A previous test attempt was blocked because the environment could not download Maven from Maven Central. The successful run above supersedes that earlier result for the current snapshot.
- Tests include standalone MockMvc checks for enrollment status mapping, response JSON, and drop outcomes, plus cross-thread lookup of all ten startup learners. They do not exercise a full HTTP workflow; learner creation and a registrations listing remain unimplemented.

## 5. Review and ownership

AI suggestions and generated changes were used as assistance, not as a substitute for reviewing the implementation. Before presenting the project as complete, the developer should review the code, decide whether the API gaps are in scope, and test the intended HTTP flows. The log should be updated if additional AI assistance is used or if features are completed, changed, or rejected.
