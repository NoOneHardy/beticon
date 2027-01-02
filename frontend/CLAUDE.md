# CLAUDE.md — Frontend

Angular 22 standalone-component app, managed with pnpm. Material 22, NgRx 22, date-fns, rxjs.

## Commands

Check a change with the Gradle tasks from the repo root, as CI does. They run the pnpm pinned in `gradle/libs.versions.toml`; the `pnpm` on the PATH can be a newer major that verifies the lockfile against the npm registry before every script, which has taken over ten minutes.

```bash
./gradlew :frontend:lint      # ng lint; pnpm lint:fix in frontend/ to auto-fix
./gradlew :frontend:test      # single Vitest run; pnpm test in frontend/ for watch mode
./gradlew :frontend:ngBuild   # production build
pnpm start                    # dev server on http://localhost:4200, run in frontend/
```

Tests use Vitest + jsdom via the Angular `unit-test` builder. Coverage is not configured. Spec files (`.spec.ts`) live next to the code.

## Structure (`src/app/`)

- `admin/` — admin panel (games/groups/teams/users/results), with its own NgRx store (`admin/store/`: actions, effects, reducers), as `dashboard/`, `home/` and `user-management/` have
- `bet-management/`, `dashboard/`, `game/`, `leaderboard/`, `home/`, `root/` (layout), `settings/`, `user-management/`, `verification/` (email flow)
- `shared/` — shared components, services, utilities, models
- `model/` — TypeScript interfaces and models

Feature routes are lazy-loaded via `loadComponent` in `app.routes.ts`. App config is in `app.config.ts`; the API base URL is set by an HTTP interceptor. No `.env` is needed.

## Code quality

The lint rules live in `eslint.config.js`. TypeScript is in strict mode.

## Bundle budgets (enforced in CI)

Initial bundle: 500kB warning / 1MB error. Component styles: 2kB warning / 10kB error.
