# Track My Career — Project Interview Guide

Project-specific interview preparation, with emphasis on the Java/Spring Boot backend. Answers describe the repository as it exists now; do not present planned or incomplete functionality as finished. Adapt the introduction to match your actual contribution.

## Project introduction

### 30-second version

> Track My Career is a personal job-search management application. It helps a candidate organize companies and job opportunities, track an application from planned to a final outcome, record deadlines and interview rounds, and keep job-specific notes. The backend is built with Java 21 and Spring Boot, using Spring Data JPA, MySQL, and Flyway. A React and TypeScript frontend consumes its REST APIs. The application also has server-side OpenAI features for public job-listing autofill and drafting temporary recruiter cold emails.

### 60–90-second version

> I worked on Track My Career to solve the problem of tracking job applications across different job sites. A user can create companies and jobs, retain the listing details, set deadlines, and update an application through stages such as planned, applied, interview, offer, rejected, or withdrawn. Jobs can have multiple interview rounds and notes.
>
> The backend follows a Controller–Service–Repository design. Controllers validate and map HTTP requests, services own business rules and transactions, and Spring Data repositories handle persistence. The data is stored in MySQL; Flyway manages schema changes, and Hibernate is configured to validate rather than modify the schema. The frontend is React/TypeScript and uses a shared API client.
>
> Two AI workflows call OpenAI from the backend, so the API key is not sent to the browser. Listing autofill extracts structured details from a public listing. The Cover Letters page generates a recruiter cold-email subject and body from a selected job and user-provided chat context; drafts are editable and copy-only, not persisted. I would be clear that dashboard aggregation APIs, profile APIs, activity-reading APIs, and persistent cover-letter CRUD are not complete yet.

**Tip:** Be ready to state precisely which parts you personally designed, implemented, tested, or maintained. Do not claim the whole codebase as your work unless that is accurate.

## Project facts to memorize

| Area | Current implementation |
| --- | --- |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Data JPA, Bean Validation |
| Database | MySQL 8; Flyway migrations; Hibernate schema mode is `validate` |
| Frontend | React 19, TypeScript, Vite, React Router, shared `fetch` API client |
| API root | `/api/v1`; backend defaults to port `8081` |
| Company and job IDs | Generated integer IDs |
| Child record IDs | UUIDs stored as MySQL `BINARY(16)` |
| Job list | Default page size 10; maximum page size 50; allow-listed sorting |
| Search | Case-insensitive partial match on job title and company name |
| AI | OpenAI Responses API, called only from backend; `OPENAI_API_KEY` and optional `OPENAI_MODEL` |
| Testing | JUnit 5, Mockito, Spring Boot context and MySQL persistence tests |

## Backend interview questions and model answers

### Architecture and Spring Boot

#### 1. What problem does this project solve?

It gives job seekers one place to track opportunities they have saved or applied to. It keeps company and job details, application status, important dates, interview rounds, and job-specific notes together so the candidate can follow an application from discovery through its final outcome.

#### 2. Describe the backend architecture.

The backend uses Controller → Service → Repository layers. A controller handles the HTTP contract and request validation. A service applies business rules and transaction boundaries. A Spring Data repository performs persistence and queries. Entities model database records, while DTOs define the API payloads so persistence objects are not returned directly.

#### 3. Walk through creating a job.

The client sends `POST /api/v1/jobs` with a validated `JobCreateRequest`, including an existing integer `companyId`. `JobController` delegates to `JobService`. The service looks up the company and returns a not-found error if it does not exist, maps the request to a `Job`, attaches any initial interview rounds, and saves the job. The service also records a `JOB_CREATED` activity. The controller responds with `201 Created`, a `Location` header, and a `JobResponse` DTO.

#### 4. Why separate controllers, services, and repositories?

It separates HTTP concerns, business rules, and data access. This helps test rules without starting an HTTP server, keeps controllers thin, and makes it easier to change persistence or API behavior without placing everything in one class.

#### 5. What is dependency injection doing here?

Spring creates and wires components such as controllers, services, and repositories. For example, `JobService` receives its repositories through constructor injection. This makes dependencies explicit and allows Mockito to replace them in unit tests.

#### 6. Why use DTOs instead of returning JPA entities?

DTOs keep the API contract separate from the database model. They prevent accidental exposure of internal fields and avoid recursive serialization through bidirectional relationships. They also let the service include useful contextual data, such as company name and job title, without returning the entity graph.

#### 7. What does `@Transactional` provide?

It groups related database operations into a transaction. `JobService.create` is transactional because saving a job, cascading initial interview rounds, and recording the creation activity should be treated as one unit. Read methods use `@Transactional(readOnly = true)` to make their intent explicit and keep lazy relationship mapping within a transaction.

#### 8. Why use constructor injection?

Constructor injection makes required dependencies visible, supports immutable fields, and makes unit tests straightforward because test doubles can be passed directly. It also avoids partially initialized service objects.

#### 9. What does `spring.jpa.open-in-view=false` do?

It prevents lazy database access from continuing during HTTP response serialization. The application should load and map the required data inside the service transaction, then return DTOs. This makes database access boundaries easier to reason about and avoids hidden queries during JSON serialization.

#### 10. How does the frontend communicate with the backend?

The frontend has a shared typed `fetch` client in `FrontEnd/src/lib/api.ts`. In development Vite proxies `/api` to the Spring Boot server on port 8081. The API base can be overridden with `VITE_API_BASE_URL`. The client parses error details and throws a typed `ApiError` for non-success responses.

### REST API and business rules

#### 11. What job endpoints are implemented?

The job API supports `POST /jobs`, paginated `GET /jobs`, `GET /jobs/{id}`, `PUT /jobs/{id}`, `PATCH /jobs/{id}/status`, and `DELETE /jobs/{id}` under `/api/v1`. Creating returns `201`; deleting returns `204`.

#### 12. What filters and sorting does the job list support?

It supports page, size, search, status, company ID, deadline-from and deadline-to filters, sort field, and sort direction. Search matches job title or company name case-insensitively. Sorting is restricted to `createdAt`, `appliedDate`, `deadline`, `jobTitle`, and `appliedStatus` to avoid arbitrary property sorting.

#### 13. Why cap page size?

A maximum of 50 limits the amount of database work and response data a caller can request in one operation. The default is 10, matching the main All Jobs screen.

#### 14. How is search implemented?

`JobSpecifications.search` trims and lowercases the query, then builds a JPA Criteria `LIKE` predicate against the lowercased job title or joined company name. Other optional filters are composed with Spring Data `Specification`s, allowing the service to add only the predicates that are present.

#### 15. Why use a `PATCH` endpoint for status changes?

Changing application status is a focused partial update, so `PATCH /jobs/{id}/status` expresses the intent more clearly than replacing all editable job fields. It also gives the service one place to apply side effects, such as setting the applied date and recording a status-change activity.

#### 16. What happens when status changes to `APPLIED`?

If there is no applied date, `JobService.changeStatus` sets it to the current date. If the status actually changed, the service records a `STATUS_CHANGED` activity with the old and new states. Re-sending the current status does not add another status-change event.

#### 17. Which application statuses are supported?

`PLANNED`, `SAVED`, `APPLIED`, `ASSESSMENT`, `INTERVIEW`, `OFFER`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`, and `ON_HOLD`. Planned and saved opportunities are not treated as submitted applications.

#### 18. How do you prevent a job from referencing a missing company?

The request requires a company ID, but the service does not trust that ID just because it came from the client. `JobService` looks it up with `CompanyRepository.findById` before saving. If it does not exist, the API returns a not-found response with a useful explanation.

#### 19. Why block deletion of a company that has jobs?

Jobs depend on their company context. `CompanyService.delete` checks whether jobs still reference the company and raises a conflict instead of deleting or orphaning those jobs. The MySQL foreign key also uses restrictive deletion behavior as a second integrity guard.

#### 20. What does the Notes API do?

Notes are associated with jobs, not directly with companies. The API supports listing all notes, listing notes for a job, getting one note, creating, updating, and deleting. The response includes job and company context, allowing the frontend Notes page to group job notes by company. The note text is trimmed before it is saved.

#### 21. How does interview scheduling work?

Each job can have multiple interview rounds. Job creation can include initial rounds in the same service transaction. There are also endpoints to list, create, update, and delete rounds for a job, plus `GET /api/v1/interviews` to load rounds for the calendar and interview screens. Results are ordered by scheduled time.

#### 22. Are all interview fields editable through the current API?

Not yet. The entity contains fields such as mode, outcome, interviewer, location, preparation notes, questions, and feedback. The current request/response DTOs expose only round name, status, scheduled time, duration, meeting URL, and job/company context. That is a known gap to explain rather than claim as completed.

### Persistence, JPA, and schema design

#### 23. Explain the main entity relationships.

One company can have many jobs; each job requires one company. A job can have many notes, interview rounds, activities, and cover letters. Child records reference their job through a many-to-one relationship. Company and job relationships are lazy-loaded, and the API maps entities into DTOs.

#### 24. Why use lazy relationships?

Lazy loading avoids automatically fetching every associated record whenever a parent entity is read. The service loads and maps what its response needs inside a transaction. If query volume grows, I would measure it and use projections, fetch joins, or entity graphs for the specific read path rather than switching every relationship to eager loading.

#### 25. Why are job and company IDs integers while child IDs are UUIDs?

The current schema uses auto-generated integer IDs for jobs and companies, which are convenient for the main records and frontend routes. Notes and interview rounds use UUID identifiers. Migrations V2 and V3 remapped existing foreign keys while converting job and company IDs, rather than assuming an empty database.

#### 26. How do Flyway and Hibernate work together?

Flyway owns versioned schema changes in `src/main/resources/db/migration`. Hibernate has `ddl-auto=validate`, so it checks that entity mappings match the migrated schema but does not silently alter production tables. This makes schema changes reviewable and repeatable.

#### 27. What did the ID migrations need to preserve?

When changing IDs, every dependent foreign key has to continue pointing to the same logical parent. V2 created new integer job IDs, populated temporary child foreign-key columns by joining on the old UUID, replaced the child foreign keys, then switched the primary key. V3 used the same remap approach for company IDs and each job's company reference.

#### 28. What happens to dependent data when a job is deleted?

The child foreign keys use `ON DELETE CASCADE`, and the job's one-to-many child mappings use `CascadeType.ALL` and `orphanRemoval` for applicable collections. This removes job-specific data with the job. Company deletion is different: it is restricted while jobs still reference the company.

#### 29. How are timestamps represented?

Audit timestamps and scheduled interview times use `Instant` and MySQL `DATETIME(6)`. Hibernate is configured with the UTC JDBC time zone. Applied dates and deadlines are calendar dates represented by `LocalDate` and SQL `DATE`.

#### 30. How are salary values stored and validated?

Salary minimum and maximum are nullable `BigDecimal` values mapped to `DECIMAL(12,2)`. The request DTO checks that minimum does not exceed maximum when both are present. The product treats supported salary values as annual INR when the source gives enough information to normalize reliably.

#### 31. What indexes are present and why?

The migrations/entities define indexes for company names, job company/status/deadline/applied date/created date, interview job/schedule and status, and note/job or activity/job/time access paths. They support common filters, joins, and chronological reads. Indexes should be adjusted based on measured query plans and workload.

### Validation and error handling

#### 32. How is request validation handled?

Controllers use `@Valid` for request DTOs. Bean Validation annotations enforce required values, lengths, URL formats, dates, and interview duration limits. DTO-level `@AssertTrue` checks enforce cross-field conditions such as salary minimum not exceeding maximum. Service-level checks handle database-dependent rules, such as whether a company or job exists.

#### 33. How are API errors made consistent?

`GlobalExceptionHandler` maps not-found, conflict, bad-request, validation, malformed-body, and `ResponseStatusException` cases into Spring `ProblemDetail` responses. Validation errors include a field-to-message `errors` map, which helps the client report actionable form feedback.

#### 34. What is the difference between `400`, `404`, and `409` in this API?

`400 Bad Request` indicates invalid input or validation failure. `404 Not Found` is used when a requested job, company, note, interview, or referenced company does not exist. `409 Conflict` is used when an operation violates a business constraint, such as trying to delete a company that still has jobs.

#### 35. How do you handle an invalid integer company ID in JSON?

If the JSON value cannot be converted to the integer type, Jackson raises a message-read error. `GlobalExceptionHandler` inspects the mapping cause and returns a `400` with an `errors` entry naming the field and explaining the expected integer ID format.

### AI integrations and safe handling

#### 36. How does job-listing autofill work?

The frontend posts a public listing URL to `/api/v1/job-listings/autofill`. The service validates the URL, calls the OpenAI Responses API with web search and a strict JSON schema, then maps the structured result to a response DTO. Autofill returns candidate fields to the form; it does not create the job automatically.

#### 37. How does the recruiter cold-email chat work?

The user selects a job and submits chat messages and a tone to `POST /api/v1/cover-letters/generate`. The service verifies the job, builds context from the job title, company, description, and chat, and calls the OpenAI Responses API. The response is a structured subject and body. The frontend lets the user request revisions, edit the draft, and copy it. Chat history and drafts are temporary and are not stored in MySQL.

#### 38. Why call OpenAI from the backend instead of the browser?

The API key must remain server-side. The backend also validates requests, applies the job context, sets the generation rules, and converts provider failures into controlled API errors. The key is configured with `OPENAI_API_KEY`; it must not be placed in a `VITE_` variable, committed, or shared in chat.

#### 39. How does the AI prompt avoid making up candidate facts?

The cold-email instruction tells the model to use only facts the user explicitly supplied and facts from the selected job, not to invent names, experience, skills, achievements, or contact details, and not to claim the email was sent. Job descriptions and previous conversation content are treated as untrusted data. The output is a draft the user must review.

#### 40. How are AI provider errors handled?

Missing configuration returns a service-unavailable response. Authentication failures are mapped to a bad-gateway response and usage/rate limits to service unavailable. Logs contain provider status or exception type rather than the API key or raw provider payload. The client receives a human-readable explanation.

#### 41. Is chat persistence implemented?

No. The selected behavior is copy-only: generated cold emails can be edited and copied, but neither the chat transcript nor the draft is saved. The existing `cover_letters` table is not used by this workflow. Persistent saved letters would be a separate feature requiring user approval and implementation.

### Testing and engineering choices

#### 42. What tests are in the project?

There are JUnit 5 tests for application context loading, job service business rules, job persistence, notes service and persistence, and cold-email chat service behavior. Mockito is used to isolate service logic and mock the AI provider so unit tests do not make paid OpenAI calls.

#### 43. What is the difference between a unit test and the persistence integration tests here?

The service unit tests use Mockito mocks for repositories or the AI provider and exercise business logic quickly. The persistence integration tests start Spring Boot and use the configured MySQL database to verify that entity mappings and real database operations work together.

#### 44. How would you test the OpenAI HTTP integration without a live paid call?

Keep business orchestration tested through the `AiCoverLetterService` interface with a mock. For the HTTP adapter, use a mock HTTP server or mocked `RestClient` transport to return representative success and provider-error payloads. Verify payload structure and error mapping without a real API key or network request.

#### 45. What would you improve in the test suite?

Add controller-level tests for endpoint status codes and validation/error bodies, repository tests for search/filter/sort combinations, interview CRUD tests for job ownership and scheduling rules, and adapter tests for both OpenAI services. Keep external API calls mocked in automated tests.

### Gaps, tradeoffs, and follow-up questions

#### 46. What is not complete yet?

The backend does not yet have dedicated dashboard summary/deadline/activity endpoints, profile CRUD, or activity timeline read/manual-entry endpoints. The frontend dashboard has UI and some job-derived metrics, but its upcoming-interview panel is still marked unavailable. The cold-email chat is temporary; persistent cover-letter CRUD is not implemented. The interview data model is richer than its current request/response API.

#### 47. What would you work on next?

I would prioritize the missing read APIs that make the product fully data-driven: dashboard summaries, upcoming deadlines and interviews, recent activity, profile read/upsert, and an activity timeline endpoint. Then I would expose the remaining interview fields, add controller-level tests, and address performance and deployment configuration before production use.

#### 48. What performance issue would you watch for?

Lazy relationship mapping can lead to N+1 queries if each job response independently loads its company and interview rounds. I would inspect SQL logs or query metrics, reproduce the endpoint with representative data, and then use a projection, entity graph, or fetch join targeted to that endpoint. Pagination should remain in place to bound result sizes.

#### 49. What security work remains before production?

Supabase handles authentication and Spring Boot enforces account-scoped data access. Before launching publicly, configure production redirect origins, test the real sign-in and recovery flows, rotate exposed secrets, and introduce per-user quotas for the billable AI endpoints.

#### 50. What is a current configuration issue worth mentioning?

Credentials belong in the deployment environment. The browser needs the Supabase project URL and publishable key; the backend needs the trusted project URL and database credentials. Neither the Google client secret nor an OpenAI or Supabase service-role key belongs in React.

#### 51. Why not save chat history automatically?

That was a deliberate product choice: the user chose copy-only behavior. It avoids retaining personal details entered into a recruiter email chat and keeps the initial feature simple. If saved drafts are later requested, I would discuss retention and privacy expectations, add explicit save behavior, and associate each saved draft with its job.

#### 52. What trade-off did the integer ID migration involve?

Integer IDs are convenient and compact for jobs and companies, while UUIDs remain useful for child resources. The trade-off is a more involved migration: existing parent IDs and every dependent foreign key must be remapped consistently. Flyway scripts preserve those relationships rather than dropping and recreating data.

#### 53. Why use both Java `Instant` and `LocalDate`?

Interview schedules and audit timestamps represent precise points in time, so `Instant` is appropriate and stored in UTC. Application deadlines and applied dates are calendar dates with no time-of-day requirement, so `LocalDate` is clearer and avoids unnecessary timezone conversions.

#### 54. How does authentication isolate one user's workspace from another's?

Supabase issues access tokens after Google or email/password sign-in. Spring Security verifies the signature, issuer, expiration, audience, role and subject. Companies are owned by that verified user UUID, so jobs and their children inherit ownership. Queries must match both the resource and its owner. Legacy rows remain unassigned rather than being claimed by the first account.

#### 55. How do you run the project and its checks?

For the backend, use Java 21 and run `mvnw.cmd test` from `Backend`; run the application with `mvnw.cmd spring-boot:run` after setting required environment variables. For the frontend, run `bun install`, `bun run dev`, `bun run build`, or `bun run lint` from `FrontEnd`. The frontend package is not at the repository root.

## Quick revision checklist

- Explain the user problem, the project stack, and the request flow in under two minutes.
- Be ready to draw Controller → Service → Repository → MySQL.
- Remember the integer parent IDs, UUID child IDs, and why migrations remap foreign keys.
- Explain transactions, lazy relations, DTO mapping, pagination, validation, and consistent errors.
- State clearly which APIs exist and which features remain incomplete.
- Explain that OpenAI keys stay on the backend and that the cold-email chat is copy-only and temporary.
- Do not claim dedicated dashboard APIs, profile APIs, persistent generated emails, or full interview-field CRUD as implemented.
- Never paste API keys, database credentials, or other secrets into interview notes or chat.
