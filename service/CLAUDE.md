# CLAUDE.md — Service

Spring Boot 4.2 backend on Java 25. Spring Data JPA (MySQL), Spring Security with JWT (JJWT), MapStruct, Lombok, Angus Mail.

## Commands

Run from the repo root:

```bash
./gradlew :service:build
./gradlew :service:lint      # Spotless with the Eclipse formatter (config/eclipse-formatter.xml); fix with :service:spotlessApply
./gradlew :service:test      # JUnit 5; @ApplicationModuleTest + embedded H2 for module tests, @WebMvcTest slice (ApiTestBase) for API tests, @SpringBootTest for end-to-end tests and for tests not yet drained into a module
./gradlew :service:bootRun   # http://localhost:26001
```

A change to an entity mapping is done once `bootRun` starts against MySQL: `ddl-auto: validate` checks the entities there, while the tests only check them on H2. It needs the MySQL container (`docker compose up -d mysql`). Stop it after the `Started ServiceApplication` line. It also applies the branch's migrations to the dev database, so prove a new migration on a throwaway container first.

## Reading code

Find the lines with `grep -n` first, then read those ranges. Read a whole file only when you change most of it.

## Configuration

`application.yml` reads its settings from environment variables: `DATABASE_HOST`/`DATABASE_USER`/`DATABASE_PW`, `SECRET_KEY` (JWT), `SMTP_*`, and the optional `BASE_URL` (frontend URL used in email links), `JOKER_DOUBLE`, `JOKER_TRIPLE`. `bootRun` loads `service/.env` (copy it from `.env.example`) into its environment through the root `build.gradle.kts`. That parser keeps everything after the `=`, so the inline `# …` comments from `.env.example` have to be deleted, or they end up in the values. The `local` profile (`--args='--spring.profiles.active=local'`) points email links at http://localhost:26000 and fixes the Joker limits.

## Where things live

The service is becoming a set of Spring Modulith application modules: top-level packages under `ch.no1hardy.service`, one per Glossary concept (`game`, `bet`, …) plus a few technical ones (`shared`, `storage`, `envelope`). ADR 0002 explains the split, ADRs 0003, 0005 and 0006 how modules work together.

- A module's root package holds only its interface: the service other modules call, plus the records, events and owned interfaces (ADR 0003) they need. Everything else sits in role sub-packages (`CODING_STANDARDS.md` "Layers"), which other modules see only through `@NamedInterface`. `shared` is the exception: it is open, so all its sub-packages are visible.
- **Module map**: read `service/docs/modules/components.puml` to learn which modules exist and who depends on whom. `ModularityTest` verifies the boundaries and keeps the diagram current: when it is out of date, the test rewrites it and fails; commit the rewritten file, so reviewers see each new dependency.
- The old layer packages (`LAYER_PACKAGES` in `ModularityTest`) are being drained: each module ticket moves one concept out of them and shortens that list. Packages on the list are missing from the diagram and unchecked by `verify()`. New code goes into the module of its concept once that module exists.

- Exceptions are mapped to `ApiError` in `GlobalExceptionHandler` (shared/error/), security exceptions in `AuthExceptionHandler` (auth/web/), which is ordered before it; `ApiResponseAdvice` (envelope/web/) wraps successful responses in the `BaseResponse` envelope and builds its GlobalData there, once, when the body is written.
- Authentication: `JwtAuthenticationFilter` (auth/web/) validates tokens. `AuthService` (auth/) gives the logged-in user's id, `UserLookup` (user/) the user's data as a record.
- Emails go out through `MailService` (notification/); the verification and password-reset texts are in `VerificationMailService` (user/service/), next to the flows that send them (`EmailVerificationService`, `PasswordResetService`).
- Helper classes: `DateHelper`, `StringHelper` (shared/helper/).
