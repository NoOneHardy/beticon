# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.
Subproject specifics live in `frontend/CLAUDE.md` and `service/CLAUDE.md`; the rules code reviews check against live in `CODING_STANDARDS.md`.

## Project Overview

**Beticon** is a betting game initially developed for the FIFA World Cup 2026, now maintained and updated for future events. It's a Gradle monorepo: `frontend/` (Angular), `service/` (Spring Boot), plus `mysql/` (database config) and `proxy/` (nginx reverse proxy).

- **Live Demo**: https://beticon-dev.no1hardy.ch

## Branches & PRs

- Work branches are named `<type>/<issue>-<slug>`, where `<type>` mirrors the conventional commit types. The type names what the change does, not the issue's label: a change to the JSON contract is never `refactor` (`CODING_STANDARDS.md` "Refactors stay refactors").
- This rules also apply to auto-generated Claude Code branches. Dependabot branches keep their generated names.
- **PR titles** are plain descriptive text prefixed with the emoji of the branch type e.g. `✨ Implement the API gateway skeleton` — no issue reference requirement. `feat` ✨, `fix` 🐛, `docs` 📝, `refactor` ♻️, `chore` 🔧. Dependabot PRs use ⬆️.
- PRs are merged with a merge commit (squash is off) whose subject is `<PR title> (#<pr>)`.
- **Feature branches always target `develop`**; `main` or `release` is reserved for releases.
- When creating a PR, link every issue its commits reference with `Closes #<n>` at the top of the body, closed issues included: a closing keyword is what links it under the PR's Development, `Refs` does not.

## Local Development

`docker-compose.yaml` pulls the service and frontend images from the private registry, so for local work start only `docker compose up -d mysql cdn proxy` and run the service (`bootRun`, port 26001) and frontend (`pnpm start`, port 4200) natively. Open the app through the proxy on http://localhost:26000: the frontend calls `/api` relative to itself, and the proxy routes it to the service. MySQL is on 26006, the CDN on 26009. The `.env` files and full steps are in `README.md`.

## CI/CD

GitHub Actions run on every push (`.github/workflows/frontend.yml`, `service.yml`): lint/tests via Gradle, then Docker build. Images are pushed to the private registry `docker.no1hardy.ch/noonehardy/beticon/...` only from the `develop` branch.

Dependabot (`.github/dependabot.yml`) opens weekly update PRs, merged by hand. Its workflow runs cannot read the Actions secrets, so a required check must pass without them. Updated by hand:

- the versions `dependabot.yml` ignores
- `node-version` and `pnpm-version` in `gradle/libs.versions.toml`, together with `frontend/Dockerfile`
- the MySQL image in both Compose files and `service.yml`

## graphify

`graphify-out/` holds a knowledge graph of this repo.

- To find where something lives or how modules connect, start with `graphify query "<question>"` (`graphify path "<A>" "<B>"` for one relationship, `graphify explain "<concept>"` for one concept). Files you already know you need are read directly.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).

## Agent skills

### Issue tracker

Issues live in GitHub Issues for `NoOneHardy/beticon` (via the `gh` CLI). Creating, starting or finishing an issue → follow `docs/agents/issue-tracker.md` (title, labels, board fields, closing).

### Triage labels

The five canonical triage roles, each label named after its role. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` + `docs/adr/` at the repo root. See `docs/agents/domain.md`.
