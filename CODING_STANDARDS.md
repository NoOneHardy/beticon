# Coding Standards

Rules reviewers (human or agent) check changes against.

## Comments

- Code carries no comments by default. A comment earns its place when **deleting it would let someone break the code unnoticed**: an ordering constraint, a framework gotcha, a workaround with its issue link. It is one or two lines, next to the statement it protects.
- What the `GLOSSARY.md` or graphify can tell needs no comment. What a type or method is for goes into its name, what it returns or leaves out into a test name, why it is designed so into an ADR. This holds for Javadoc and test classes too.
- The Javadoc of a `package-info.java` is the exception: it may say what the module is for.
- Existing comments that fail these rules are removed from the classes and methods a change rewrites or moves.
- The review lists every comment the diff adds, each with keep or delete and, for a keep, what could break without it. A delete is a hard violation. `package-info.java` Javadoc is left off the list.
- A comment sits on the code it explains, never on another method's behaviour.
- If a comment is needed to tell two methods apart, rename them.

## Lint and formatter rules

- A new lint or formatter setting that changes the shape of existing code changes the house style. The PR lists each new shape with one before/after example.
- Prefer the rule's options that keep the existing style over rewriting the code to fit the rule's defaults.

## Service (Java)

### Layers

The old layer packages (`controller`, `service`, `front`, `mapper`, `model`, …) are being drained into modules. These rules describe the target; code still in a layer package meets them when its module ticket moves it.

- A module's root package holds only its interface (`service/CLAUDE.md` "Where things live"). The rest is sorted into role sub-packages. The usual ones are a guide, and a module has only those it needs:
  - `web`: controllers and their request and response DTOs, servlet filters and exception advice
  - `service`: internal services and event listeners
  - `persistence`: JPA entities and repositories
  - `mapping`: MapStruct mappers
  - `domain`: value records and the rules of the concept
  - `config`: `@Configuration` classes
- Ask the user before adding a folder that isn't listed here. `shared` is sorted by topic instead (`error`, `persistence`, `mapping`, `helper`, ADR 0002).
- Every write use case is `@Transactional` at its entry point into the module, so a write that fails halfway saves nothing (ADR 0003). A use case that writes nothing to the database, such as one that only stores a file, has none.
- One controller per concept, in the module that owns it. Admin is a role, not a concept: an admin endpoint lives in the module that owns what it changes.
- Business logic lives in service classes and `domain`, not controllers.
- API contracts expose DTOs, mapped from entities with MapStruct.

### DTOs

- DTOs carry data only; their checks live where "Validation" puts them.
- A DTO value that may be missing is `Optional<T>`, so the caller sees it can be absent and doesn't null-check by hand.

### Validation

The old layer packages are being drained: validation and derivation methods still on their DTOs (`UserReq.validate*()`, `BetReq.scoreline()`, …) move out with the module's ticket, which also adds the value records that don't exist yet (`Username`, `EmailAddress`).

| Kind of rule | Examples | Lives in |
|---|---|---|
| **Value rule**: what makes one value valid, whatever the use case | username length, email pattern, goals not negative, a Joker outside 1 to 3 becomes 1 | the owning module's `domain` |
| **Use-case rule**: what one operation needs | required fields, the username is free, the current password matches | the module's service |

- A value rule is a value record that checks itself in its compact constructor (`Username`, `EmailAddress`). Input that is skipped instead of rejected goes through a factory that returns an `Optional`, e.g. a `Scoreline` built from the goals of a request.
- The service builds the value records from the DTO. Whether invalid input is skipped or rejected is the use case's choice, and it must still be able to tell invalid from blank input: negative goals leave a Bet untouched, blank goals remove it.
- `web` validates nothing: it deserializes and hands over. Request DTOs are plain data, without `validate*()`, `isValid()` or normalizing methods. Defaults in the compact constructor are fine.
- Explicit checks, no Bean Validation on requests. Bean Validation stays only as a persistence guard on entities and embeddables: `Scoreline` itself rejects missing and negative goals that way. Method and constructor parameters carry no `@NotNull`; those still there go when their code moves.
- Entities keep their `String` fields: a value record such as `Username` is built to check, without a JPA converter.

### Records for immutable objects

- An object that does not change after it is built is a Java `record`, not a Lombok `@Data` class: request and response DTOs, value objects, JPA embeddables (e.g. `Scoreline`), error payloads.
- Classes stay classes only where they must be mutable or extend something: JPA entities, Spring beans, exceptions.
- Defaults (an empty list, `false`, `0`) go in the record's compact constructor.
- A record cannot extend another record. Reuse one by composition; for a response DTO that has to stay flat in JSON, annotate the composed component with `@JsonUnwrapped` (see `ExtendedTeamRes`).
- Related DTOs use the same field names for the same thing.

### No builders on records

- Records have no `@Builder` and no `toBuilder()`. Build them with the canonical constructor, in production code and in tests.
- A class keeps a builder only while something uses it; an unused builder is removed.

### Derived values, not mutation

- A request is never changed in place (no `clamp()`-style methods). A value derived from a request is built in `domain` as a new value, e.g. a `Scoreline` whose missing score counts as 0, or a Joker that is 1 when the request's is outside 1 to 3.
- Name a derivation after what it does. A method that only fills in a missing value is not "clamped".
- A derivation does not throw on input that validation rejects anyway; it returns an empty `Optional` when there is nothing to derive from (both goals are missing).

### Domain types over loose values

- Values that always travel together become one type (the home and guest goals are a `Scoreline`), and the rule that belongs to them lives on that type, not repeated at each call site.
- Scoring rules (point values, Joker multiplication, winner/tie/total checks) live in the Scoring module (`model/game/Scoring` and `PointsBreakdown`, and `game/Scoreline`) and nowhere else.

### Table names

- Every entity names its table with `@Table(name = …)`, so moving or renaming the class never changes the schema.
- Table names are snake_case. A name that is a reserved word in MySQL takes the `beticon_` prefix (`beticon_user`, not `user`).
- `beticon-user` and `beticon-group` predate this rule; they are renamed by a schema migration of their own, not inside another change.

### Refactors stay refactors

- A refactor does not change behaviour beyond what the refactor itself forces. If it has to, the change is named in the PR and covered by a test.
- A behaviour change that is a decision of its own (e.g. a new validation rule) gets its own issue, not a ride inside a refactor.
- The JSON contract of the API does not change in a refactor; check it with a serialization test when a DTO's shape is touched.

### Tests

- Tests are written first, integration tests included. Each new test is seen failing for the reason it claims before it is made green.

The test tree mirrors the module structure. The old layer packages are being drained: each module ticket moves and converts the tests of the code it moves, and tests still in a layer package and the helpers in the root test package stay as they are until then.

- A test sits in the same module and role sub-package as its subject (`GameControllerTest` in `game.web`). Admin endpoint tests follow their endpoints to the owning modules.
- A service, persistence or mapper test that needs a Spring context is an `@ApplicationModuleTest` in the default STANDALONE mode: the module plus `shared`, with the other modules' interfaces it calls as `@MockitoBean`s. A listener is tested in its own module by publishing its event.
  - Until the layer packages are gone, it sets `verifyAutomatically = false`: the automatic check doesn't know the ignore list of `ModularityTest`.
- API tests extend the one shared `ApiTestBase` (`@WebMvcTest`, every module's services mocked), so they share one context. A mock a new API test needs is declared there. `ApiTestBase` lives in the root test package, the API tests in their module's `web`.
- Test helpers follow the types they build: Game fixtures in `game`, Bet fixtures in `bet`, security helpers in `auth`, generic ones in `shared`. Fixtures refer to other modules by ID (ADR 0005).
- A new test that crosses code not yet in a module goes into the layer package of that code, until a module ticket splits it.
- Besides `ApiTestBase`, the root test package holds only app-wide tests: context loads, `ModularityTest`, and a few `@SpringBootTest` end-to-end tests for chains that cross modules.

## Frontend (Angular)

- Mechanical frontend rules are enforced by `frontend/eslint.config.js`.
- Business logic goes in `@Injectable()` services. Models live in `shared/model/` or a feature-specific `model/` folder.
- State is held in signals (`signal()`, `computed()`, `store.selectSignal`, `toSignal`), not plain fields.
- Styles are SCSS, scoped to the component; Material theming goes in `theming.scss`.
