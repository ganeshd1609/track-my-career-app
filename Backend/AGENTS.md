# Repository Guidelines

## Project Structure & Module Organization

Source/tests: `src/main/java/`, `src/test/java/`; resources/migrations: `src/main/resources/`; collection: `postman/`. Frontend: `../FrontEnd/` uses React, Tailwind v4, shadcn/ui, and Bun. Its visual references are the screens in `../FrontEnd/Track My Career – Dashboard Mockup-project/`.

## Build, Test, and Development Commands

Maven Wrapper commands:

- `./mvnw clean package` (`mvnw.cmd clean package` on Windows): build.
- `./mvnw test` (`mvnw.cmd test` on Windows): run tests.
- `./mvnw spring-boot:run` (`mvnw.cmd spring-boot:run` on Windows): start API.

Require Java 21/`JAVA_HOME`; configure MySQL through `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables. Never commit credentials.

Run frontend Bun commands from the frontend package root.

Import `postman/TrackMyCareer-Jobs.postman_collection.json` to exercise the Job API. Use a signed-in user's bearer access token and that user's `companyId` and `jobId`. Never export tokens with a collection.

## Coding Style & Naming Conventions

Use Java 21, four-space indentation, `UpperCamelCase` classes, and `lowerCamelCase` fields/methods. Use generated integer IDs for companies and jobs, UUID IDs for child records, lazy relationships, validated DTOs, and Flyway migrations. Never expose entities.

## Backend Layering

Keep all controllers in `controller/` and all services in `service/`. Follow Controller -> Service -> Repository: controllers handle HTTP/DTO mapping, services handle rules and transactions, repositories handle queries. Keep DTOs and repositories grouped by feature.

## Required Controllers

All routes use `/api/v1`:

- `JobController`: CRUD, status changes, and paginated listing at `GET /jobs`. Listing accepts `search` (case-insensitive partial match on job title or company name), `page`, `size` (maximum 50), `status`, `companyId`, `deadlineFrom`, `deadlineTo`, `sortBy`, and `sortDirection`.
- `CompanyController`: CRUD and job summaries `/companies`.
- `NoteController`: CRUD `/jobs/{jobId}/notes`, `/notes/{id}`.
- `InterviewRoundController`: list/create/update/delete rounds at `/jobs/{jobId}/interviews` (round IDs are UUIDs; job IDs are integers).
- `InterviewCalendarController`: list all interview rounds, including job and company context, at `GET /interviews` for the calendar and interviews views.
- `JobListingController`: extract public listing details for the Add Job form with `POST /job-listings/autofill`. Use OpenAI Responses API web search and strict structured output (`text.format`); keep extraction in the service layer.
- `ApplicationActivityController`: timeline `/jobs/{jobId}/activities`.
- `CoverLetterController`: temporary cold-email chat generation `/cover-letters/generate`; chat and drafts are not persisted.
- `UserProfileController`: read/upsert `/profile`.
- `DashboardController`: summary, deadlines, interviews, activities `/dashboard/*`.

## API Errors

For job create/update, `companyId` must be an integer ID of an existing company. Return `404 Not Found` with a human-readable detail when that company does not exist; return `400 Bad Request` with a field-specific `errors.companyId` message when the ID has an invalid format. Keep error responses consistent with `GlobalExceptionHandler`.

For listing autofill, accept only public HTTP(S) URLs. Return extracted fields without creating a job; the form remains editable and handles matching or creating a company. Normalize salary to annual INR only when the listing provides enough information; leave unavailable amounts null. Map `ResponseStatusException` to a `ProblemDetail` with a useful `detail`; map OpenAI authentication failures to `502`, usage limits to `503`, and never return or log the API key or raw provider payload.

## Frontend UI Design

Use the screens in `../FrontEnd/Track My Career – Dashboard Mockup-project/` as the visual source for Dashboard, All Jobs, Companies, Interviews, Notes, Add Job, Job Details, Company Details, Calendar, Cover Letters, Profile, Reports, and Settings. The mockup is a bundled reference; implement the product in React rather than embedding the exported HTML. Match its light theme: warm off-white surfaces (`#F7F5F1`), violet accents (`#7C3AED`), muted text, subtle borders, rounded cards, and Inter typography. Keep the navigation at the top, with global search, theme control, and page-level primary action. Keep each page's hierarchy: dashboard metrics and pipeline/deadlines, jobs table and filters, company cards, interview schedule, split notes view, and grouped Add Job form. Use real API-backed data and functional controls; adapt the layouts for smaller screens while retaining this visual hierarchy. The Calendar view supports week/month navigation and interview details on hover, including date/time, duration, job/company, and an optional meeting link. The supplied screens show the light theme; use the same tokens consistently if implementing a dark theme.

## Data Model

Use auto-generated integer (`INT`) IDs for `Company.id`, `Job.id`, and child `job_id` foreign keys. Keep UUID IDs stored as MySQL `BINARY(16)` for child records' own primary keys. `Job.company_id` references `Company.id`; declare indexes for foreign keys and query fields.

- **Company:** `companyName` required `VARCHAR`; `about` is `TEXT`.
- **Job:** required `jobTitle` (`VARCHAR`), `jobDescription` (`TEXT`), `appliedStatus` (enum stored as string), `appliedDate`/`deadline` (`LocalDate`/`DATE`), and required company FK.
- **Note / CoverLetter:** note and letter content use `TEXT`; each has a job FK.
- The copy-only recruiter email chat does not create `CoverLetter` rows; use that table only if persistent saved letters are approved separately.
- **InterviewRound:** generated UUID primary key, integer `job_id` foreign key, required round name/status/scheduled time/duration, and nullable `meeting_url` (`VARCHAR(2048)`). Use `Instant` stored as UTC `DATETIME(6)` for `scheduledAt`; validate `durationMinutes` from 1 through 1440 and validate a supplied meeting URL. `JobCreateRequest` may include an `interviewRounds` array; save those rounds with the job in the same transaction. Include interview meeting links in API responses for calendar display.
- **Activity:** occurrence times use `Instant` stored as UTC `DATETIME(6)`.
- **UserProfile:** one profile record; `fullName` is required, other profile content may be `TEXT`.

Salary bounds are nullable `BigDecimal`/`DECIMAL(12,2)` in INR per year; minimum must not exceed maximum. Store other timestamps as UTC `DATETIME(6)`. Job deletion removes dependents; block company deletion while jobs reference it.

## Testing Guidelines

Use JUnit 5 `*Test` classes. Cover services, controllers, validation, and repositories; run `./mvnw test` before submitting.

## Commit & Pull Request Guidelines

No Git history exists. Use imperative commits (e.g. `feat(job): add filters`); summarize changes/tests in PRs.

## Security & Project Instructions

Keep DB/GPT credentials in environment variables. Job autofill and cold-email generation read `OPENAI_API_KEY` and optional `OPENAI_MODEL` (default `gpt-4.1-mini`); the key stays server-side and is read at backend startup, so restart Spring Boot after changing it. Never place provider secrets in React code, tracked files, logs, or chat. The local `.vscode/settings.json` is Git-ignored; keep real secrets local. Supabase Auth establishes identity; derive ownership from the verified JWT subject, never a request parameter. Scope all application queries and writes to the current account. Legacy unassigned records must stay inaccessible. Future profile, dashboard and timeline endpoints must also enforce ownership; do not expose the legacy singleton profile. Follow `project_scope.md`; API: `/api/v1`.
