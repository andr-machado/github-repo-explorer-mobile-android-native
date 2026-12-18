# README — GitHub Repo Explorer

A focused Android app for searching public GitHub repositories, inspecting their recent commit history, and bookmarking projects for offline access.

---

## What the Project Is

- A **single-user, unauthenticated, client-only** Android application.
- Core journey:
  **Search → Results → Repository Detail → Commit History → Bookmark → Bookmarks**
- Bookmarks are stored locally and remain available offline; repository and commit data require network connectivity.
- Every screen resolves to one typed state (`Loading`, `Success`, `Empty`, `Error`, `Offline`, `RateLimited`), and every failure maps to a clear user-facing message with a recovery action.

---

## Why It Exists

- Solves a small, real developer workflow problem: quick repository discovery plus local bookmarking.
- Doubles as a portfolio project demonstrating **Android architecture, resilience, and automated testing** — the portfolio value is a stated first-class goal, not a side effect.

---

## Scope — In / Out

**In scope:**

- Repository search
- Repository detail + commit history
- Local bookmarks
- Consistent handling of loading, empty, error, offline, and rate-limited states

**Out of scope:**

- GitHub authentication
- Starring repositories
- Social features
- Custom backend / cloud sync
- Play Store release
- Multi-module architecture

Full rationale lives in the PRD's **Non-Goals** section.

---

## Project Status

- **Current stage:** M1 — Foundations, **Phase 3 complete (Domain and Data Contracts)**.
- **What this means:** The architectural contracts are in place — domain models, the typed error hierarchy, the repository interface, remote DTOs + GitHub API, the Room entity + DAO, mappers, and use case skeletons. Infrastructure wiring (Hilt modules, network/database setup), navigation, tests, and CI quality gates arrive in Phases 4–8.

**Implemented so far:**

- **Phases 1–2:**
  - Single-module Android project, Gradle Wrapper, version catalog (`libs.versions.toml`), aligned toolchain.
  - Core dependencies present: Jetpack Compose (Material 3), Navigation Compose, Hilt (plugin + runtime + compiler), Retrofit + OkHttp, Room (runtime + compiler + schema export), Kotlin Coroutines + Flow, KSP.
  - Skeleton CI on push/PR (build job only).
  - Package structure under the target base package.
  - `@HiltAndroidApp` Application class, `@AndroidEntryPoint` `MainActivity`, Material 3 theme (light/dark).
- **Phase 3:**
  - **Domain models:** `Repo`, `RepoDetail`, `Commit`.
  - **Typed error model:** `AppResult` (`Success` / `Error`), `RootError`, and the `DataError` hierarchy (`Network`, `Remote` including `TooManyRequests(resetTimeEpochSeconds)`, `Local`).
  - **Repository contract:** `RepoRepository` interface (search, commit history, bookmark add/remove, observe bookmarks).
  - **Remote contracts:** `GithubApi` Retrofit interface + `GithubRepositoryDto` / `GithubCommitDto`.
  - **Local contracts:** `RepoEntity` (Room entity), `BookmarkDao` (Room DAO), schema versioning and export configured.
  - **Mappers:** DTO → domain and entity → domain mapping functions.
  - **Skeletons:** `RepoRepositoryImpl` and the four use cases (`SearchReposUseCase`, `GetCommitHistoryUseCase`, `BookmarkRepoUseCase`, `GetBookmarksUseCase`) declared with `TODO()` bodies.

**Not yet implemented:**

- **Phases 4–8:** Hilt `NetworkModule` / `DatabaseModule` / `RepositoryModule`, navigation graph and screen shells, JVM test infrastructure, Android Lint / Detekt / coverage reporting, final README + milestone closure.
- **Features (M2–M4):** search behavior, commit history retrieval, bookmarks UI.
- **No feature behavior yet** — no live GitHub API calls at runtime, no database reads/writes, repository and use case methods are `TODO()` stubs.

---

## Tech Stack

**Present in the project:**

- Kotlin, Jetpack Compose (Material 3)
- Navigation Compose
- Hilt (plugin + runtime + compiler)
- Retrofit + OkHttp
- Room (runtime + compiler + schema export)
- Kotlin Coroutines + Flow
- KSP for Hilt and Room annotation processing

**Planned (arrive in Phases 6–7):**

- JUnit, MockK, Kotlin Coroutines Test, Turbine (only if needed for Flow assertions)
- Detekt (Kotlin static analysis)
- Kover (coverage reporting)

---

## Repository Layout

Single `app` module. Source root is `com.andrl4b.githubexplorer`, with the layered structure nested beneath it:

```text
com.andrl4b.githubexplorer/
├── di/                       # Hilt modules (Phase 4)
├── presentation/
│   ├── search/               # Search screen + ViewModel (Phase 5+)
│   ├── repository/           # Detail + commits (Phase 5+)
│   └── bookmarks/            # Bookmarks screen (Phase 5+)
├── domain/
│   ├── model/                # Repo, RepoDetail, Commit
│   ├── error/                # AppResult, RootError, DataError
│   ├── repository/           # RepoRepository interface
│   └── usecase/              # Four use case skeletons
└── data/
    ├── repository/           # RepoRepositoryImpl (TODO() bodies)
    ├── remote/
    │   ├── GithubApi.kt      # Retrofit interface
    │   └── dto/              # GithubRepositoryDto, GithubCommitDto
    ├── local/                # RepoEntity, BookmarkDao
    └── mapper/               # DTO/entity → domain mappers
```

Dependency direction: **presentation → domain ← data**. The domain layer does not import from `data/` or `presentation/`, and it is independent of Retrofit, Room, Android UI, and Hilt.

---

## Architecture at a Glance

- **MVVM + selective Clean Architecture** (single module).
- **Domain layer** owns the models, the error hierarchy, the repository contract, and use cases. Use cases depend on the `RepoRepository` abstraction, not on Retrofit or Room.
- **Data layer** implements the contract. `RepoRepositoryImpl` is responsible for:
  - Selecting the data source (GitHub API vs Room).
  - Mapping DTOs/entities to domain models.
  - Converting data-source failures into typed `DataError` values at the data boundary.
  - Never letting Retrofit/HTTP/Room exceptions cross into the domain.
- **Bookmarks-only offline:** Room stores bookmarks only. Repository search and commit history are always remote and are never cached.

### Error Model

`AppResult<D, E : RootError>` is the operation result type (`Success` / `Error`). The `DataError` hierarchy is the single source of truth for expected failures:

```text
RootError
└── DataError
    ├── Network   → RequestTimeout, NoInternet, Unknown
    ├── Remote    → TooManyRequests(resetTimeEpochSeconds?), ServerError, NotFound
    └── Local     → DiskFull, NotFound
```

- Rate-limit failures preserve the reset timestamp when available and are never auto-retried.
- `DataError` contains no UI strings; the presentation layer owns all user-facing copy.
- ViewModels map domain errors to screen states (`Offline`, `RateLimited`, `Error`, etc.).

---

## Documentation

- [Product Requirements Document — problem, goals, non-goals, flows, milestones.](docs/PRD.md)
- [Technical Design Document — architecture, error model, data contracts.](docs/TDD.md)
- [M1 — Foundations Step-by-Step Plan — detailed implementation sequence for this milestone.](docs/M1Fundations.md)
- [Architecture Decision Records — numbered files capturing architectural decisions.](docs/ADR/README.md)

---

## Building & Running

```bash
# Build the debug APK
./gradlew assembleDebug

# Install on a connected device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- **No GitHub account or API key required.** The app uses GitHub's unauthenticated public REST API only; rate limits are handled as a first-class UI state rather than a generic error, so anyone can clone and run immediately.
- **Tests:** `./gradlew testDebugUnitTest` is wired to the build, but feature tests are intentionally deferred — JVM test infrastructure and the first meaningful test arrive in **Phase 6**, and CI quality gates (lint, Detekt, coverage) in **Phase 7**.
- **CI at this stage:** a single `build` job runs on push and pull requests. Test, lint, and coverage jobs are appended in Phases 6–7.

---

## Roadmap

- **M1 — Foundations:** ✅ scaffolding, toolchain, dependencies; ✅ package structure, application shell, Material 3 theme; ✅ domain + data contracts; ⏳ DI + infrastructure (Phase 4); ⏳ navigation + screen shells (Phase 5); ⏳ test infra + initial tests (Phase 6); ⏳ quality gates + coverage (Phase 7); ⏳ final verification + README (Phase 8).
- **M2 — Search (MVP).**
- **M3 — Repository Detail & Commit History.**
- **M4 — Bookmarks.**
- **M5 — Resilience, Quality & Documentation.**

---

*This README evolves alongside the project. Expect it to grow through the remaining M1 phases and each subsequent milestone.*