# M1 — Foundations: Step-by-Step Plan

## Phase 1 — Project Scaffolding and Build Configuration

**Goal:** Establish a reproducible Android project that builds locally and in GitHub Actions.

### 1.1 — Create the Android project

- Create the GitHub repository and initialize the Android project.
- Configure a single app module.
- Commit the Gradle Wrapper and configure `.gitignore`.
- Configure .gitignore (`ignore local.properties`, `.idea/`, `build/`, `*.iml`, `.gradle/`)
- Create an initial README.

### 1.2 — Configure the build toolchain

- Create a Gradle version catalog (`libs.versions.toml`).
- Align compatible versions of Gradle, Android Gradle Plugin (AGP), Kotlin, JDK, and Compose tooling.
- Configure `compileSdk`, `minSdk`, `targetSdk`, application ID, and build types.
- Ensure the project builds from a clean checkout.

### 1.3 — Add core dependencies

- Jetpack Compose + Compose compiler (pinned to Kotlin version)
- Navigation Compose
- Hilt (plugin + runtime + compiler)
- Retrofit + OkHttp
- Room (runtime + compiler + schema export config)
- Kotlin Coroutines + Flow
- Configure KSP for Hilt and Room (or KAPT if versions require)
- Configure Room schema export directory and version tracking

### 1.4 — Add skeleton CI

- Create .github/workflows/ci.yml
- Trigger on push and pull_request
- Add checkout, JDK 17 setup, and Gradle caching steps
- Add ./gradlew assembleDebug step
- Confirm the workflow passes on GitHub

### Exit Criteria

- Project builds locally from a clean checkout: ./gradlew clean assembleDebug
- Remote CI workflow passes on push and on PR
- App package launches without crashes (verify with adb install + launch)
- Branch protection on develop requires the build status check

---

## Phase 2 — Package Structure and Application Shell

**Goal:** Establish the application entry point and intended architectural boundaries without creating empty placeholder classes. The app should launch with Hilt
initialized and Material 3 theming applied — no feature code, no network calls

### 2.1 — Create the package structure

- Create `di/` for dependency injection configuration.
- Create `presentation/search/` for Search UI components and state.
- Create `presentation/repository/` for repository details and commit history.
- Create `presentation/bookmarks/` for bookmarked repositories.
- Create `domain/model/` for domain models.
- Create `domain/repository/` for repository contracts.
- Create `domain/usecase/` for use cases.
- Create `data/remote/dto/` for API DTOs.
- Create `data/local/` for Room database components.
- Create `data/mapper/` for data-to-domain mapping.
- Create `data/repository/` for repository implementations.

> Note: Empty packages do not need placeholder Kotlin files. Add source files when they contain actual declarations.

### 2.2 — Configure the application entry point

- Create the `Application` subclass annotated with `@HiltAndroidApp`.
- Create `MainActivity` annotated with `@AndroidEntryPoint`.
- Register the application class and activity in `AndroidManifest.xml`.
- Configure the initial Material 3 theme.
- Create a minimal Compose content root.

### 2.3 — Verify application startup

- Build and launch the app on an emulator or device.
- Confirm Hilt initializes successfully.
- Confirm startup does not require a network connection or a GitHub API response.

### Exit Criteria

- `./gradlew` assembleDebug passes
- App launches without crashes on an emulator or device
- Hilt initializes cleanly at startup
- Material 3 theme renders (light and dark modes both work)
- All 11 packages exist under the base package
- CI build job is still green on the PR

---

## Phase 3 — Domain and Data Contracts

**Goal:** Define the contracts that infrastructure and UI code will use before wiring
dependencies. After this issue, every boundary is typed: domain models, error
hierarchy, repository interface, remote DTOs, local entity/DAO, mappers, and
use case skeletons. Nothing here talks to the network or the database yet —
it only declares the shape.

### 3.1 — Define domain models

- Implement `Repo`.
- Implement `RepoDetail`.
- Implement `Commit`.
- Keep domain models independent of Retrofit DTOs, Room entities, and Android framework types.

### 3.2 — Define the domain error model

- Implement `RootError` and the `DataError` hierarchy from the TDD.
- Implement the specified network errors.
- Implement the specified remote errors, including rate limiting, serialization, server errors, payload-too-large, and not-found cases.
- Implement the specified local error cases.
- Preserve the rate-limit reset timestamp where applicable.
- Implement the generic `Result<out D, out E : RootError>` with `Success` and `Error`.

### 3.3 — Define the repository contract

- Create the `RepoRepository` interface in the domain layer.
- Define the public repository search operation.
- Define the commit-history retrieval operation.
- Define the local bookmark add and remove operations.
- Define the operation to retrieve or observe saved bookmarks.
- Use domain models and typed results at the domain boundary.
- Ensure the interface does not expose Retrofit responses, DTOs, or Room entities.

### 3.4 — Define remote data contracts

- Create the `GithubApi` Retrofit interface.
- Define DTOs for repository search (GithubRepositoryDto) and commit history (GithubCommitDto).
- Align endpoint declarations with the API requirements in the TDD.
- Document required request headers and rate-limit response headers in the API design.

### 3.5 — Define local data contracts

- Create `RepoEntity` for locally bookmarked repositories.
- Define the `BookmarkDao` operations required by the repository contract.
- Define the Room database schema and versioning strategy.
- Ensure Room stores bookmarks only, do not introduce repository-search or commit-history caching.

### 3.6 — Define mapping and implementation contracts

- Create the required DTO-to-domain mapper.
- Create the entity-to-domain mapper where needed.
- Declare `RepoRepositoryImpl` implementing `RepoRepository`.
- Define `SearchReposUseCase`.
- Define `GetCommitHistoryUseCase`.
- Define `BookmarkRepoUseCase`.
- Define `GetBookmarksUseCase`.
- Keep implementation details out of the domain layer.

### Exit Criteria

- `./gradlew` assembleDebug passes
- Dependencies point the correct way: presentation → domain ← data
(domain has no imports from data or presentation)
- RepoRepository exposes only domain types — no DTOs, entities, or Retrofit types
- Result and the RootError/DataError hierarchy compile and are used by RepoRepository
- GithubApi interface compiles with Retrofit annotations
- BookmarkDao compiles with Room annotations
- RepoEntity is the only Room entity in the schema (bookmarks only)
- Mappers exist and have signatures matching domain models
- Use case classes exist with the method signatures they will later implement
- CI build job is still green on the PR

---

## Phase 4 — Dependency Injection and Infrastructure

**Goal:** Wire the contracts and infrastructure using Hilt, OkHttp/Retrofit, Room,
and the repository bindings. The app must launch with a fully resolved
dependency graph and no network requirement.

### 4.1 — Configure network dependencies

- Create `NetworkModule`.
- Provide the configured OkHttp client.
- Provide Retrofit with the correct base URL and converters.
- Provide the `GithubApi` instance.
- Configure required headers and timeouts according to the TDD.
- Avoid introducing authentication or an API token.

### 4.2 — Configure database dependencies

- Create `DatabaseModule`.
- Provide the Room database instance.
- Provide `BookmarkDao`.
- Configure schema export and versioning consistently with Phase 3.

### 4.3 — Bind repository implementations

- Create `RepositoryModule`.
- Bind `RepoRepository` to `RepoRepositoryImpl`.
- Use constructor injection for classes Hilt can construct directly.
- Use `@Binds` or `@Provides` only where Hilt cannot construct the type itself
  (interface → implementation binding is the canonical `@Binds` case)

### 4.4 — Verify dependency resolution

- Compile the project with Hilt configured.
- Resolve the dependencies required by the application shell.
- Confirm application startup does not require a live GitHub API request.
- Fix missing bindings, dependency cycles, or incorrect module configuration.

### Exit Criteria

- `./gradlew` assembleDebug passes
- Hilt graph compiles — no MissingBinding, no DependencyCycle, no DuplicateBindings
- App launches without crashes and without a network connection
 -RepoRepository is injectable (verify by injecting it into a temporary
`@HiltViewModel` or into `MainActivity` and logging `toString()`)
- GithubApi and BookmarkDao are injectable
- RepoRepositoryImpl methods still have TODO() bodies — this phase wires, it does not implement
- CI build job is still green on the PR

---

## Phase 5 — Navigation and Compose Screen Shells

**Goal:** Establish the navigation structure and basic screen shells without implementing
feature behavior. After this issue, three destinations are reachable (Search,
Repository Detail, Bookmarks), Search is the initial route, and Back works.
No API calls, no view models, no repository usage — just navigation + visible UI.

### 5.1 — Configure navigation

- Add a centralized navigation graph.
- Define destinations for Search, Repository Detail, and Bookmarks.
- Set Search as the initial destination.
- Define a route argument that identifies the selected repository.
- Use type-safe routes if supported by the selected Navigation Compose version; otherwise, centralize route definitions and argument keys.

### 5.2 — Create screen shells

- Create the Search screen shell.
- Create the Repository Detail screen shell.
- Create the Bookmarks screen shell.
- Apply the Material 3 theme consistently.
- Add basic screen titles or temporary content sufficient to identify each destination.
- Add bottom navigation only if it supports the intended UX; it is not mandatory for M1.
- Add a temporary navigation action from Search to Repository Detail
  (e.g., a button with a hardcoded repo identifier) so 5.3 can be verified

### 5.3 — Verify navigation behavior

- Launch directly into Search.
- Navigate from Search to Repository Detail.
- Navigate to Bookmarks.
- Verify expected Back behavior.
- Verify navigation does not require a successful API call.
- Confirm no feature behavior or offline caching has been accidentally introduced.

### Exit Criteria

- `./gradlew` assembleDebug passes
- Search is the initial destination on app launch
- All three destinations are reachable
- Back navigation returns to the correct screen from Detail
- Navigation works with airplane mode ON (no API dependency)
- Material 3 theme is applied consistently (light and dark modes)
- No view models, no repository injection, no API calls in any screen
(grep for RepoRepository, GithubApi, viewModel() should return nothing
in presentation/ at this point)
- CI build job is still green on the PR

---

## Phase 6 — Test Infrastructure and Initial Automated Tests

**Goal:** Establish a working JVM unit-testing workflow without testing features that do
not exist yet. One meaningful test, running locally and in CI, is the deliverable.
Feature tests are deliberately deferred to the milestones that implement them.

### 6.1 — Configure JVM unit testing

- Add JUnit. Default to JUnit 4 for Android — JUnit 5 works but requires extra
  config and has weaker IDE support. If choosing JUnit 5, verify compatibility
  with the AGP version and document the decision.
- Choose MockK or Mockito, avoid adding both without a concrete need.
- Configure Kotlin Coroutines Test.
- Add Turbine only if it is needed to test Flow emissions.
- Configure the local test source set.
- CCreate `MainDispatcherRule` — a JUnit TestRule that swaps Dispatchers.Main
  with `StandardTestDispatcher` or `UnconfinedTestDispatcher`

### 6.2 — Add test utilities

- Create shared test fixtures or factories where they reduce duplication.
- Establish a consistent pattern for constructing test objects.
- Prefer constructor injection + fakes over deep mocking for domain/use cases
- Use mocks only for true boundaries (network, database, time).

### 6.3 — Add an initial meaningful unit test

Pick one of these targets — whichever already has behavior worth testing:

- Option A: A mapper (e.g., GithubRepositoryDto → Repo or RepoEntity → Repo).
- Option B: The Result sealed type (success/failure construction, equality).
- Option C: A pure function in the error hierarchy (e.g., rate-limit reset timestamp conversion).

Then: 

- Write the test.
- Run the test locally.
- Break the code under test deliberately (e.g., change a mapping field, invert a branch) and confirm the test fails
- Revert the deliberate break and confirm the test passes again

### 6.4 — Add unit tests to CI

- Append a test job to `.github/workflows/ci.yml`
- Configure the test job to depend on the build job (needs: build)
- Add checkout, JDK setup, and Gradle caching steps
- Add `./gradlew` testDebugUnitTest step
- Upload the test report as an artifact (`actions/upload-artifact@v4`, `if: always()`)
- Confirm the test job fails when a test fails (deliberately break the test, push, verify red, revert)
- Confirm both build and test jobs pass on the PR

### 6.5 — Deliberately defer feature-specific testing

- **Compose UI tests:** Defer until screens have meaningful UI behavior and interactions to validate.
- **Room DAO tests:** Defer until the Room schema and DAO operations are implemented.
- **Espresso:** Defer instrumentation-based UI interaction tests until they are needed.
- **Hilt instrumentation-test runner:** Defer until a real instrumented test requires it
 
Do not add a Hilt instrumentation-test runner or extra test infrastructure solely to check a box. Add them when a real test requires them.

### Exit Criteria:

- `./gradlew` testDebugUnitTest passes locally
- The test fails when the code under test is deliberately broken (demonstrated once during this phase)
- The test CI job passes on the PR
- The test CI job fails when a test is broken (demonstrated once during this phase)
- Test report is uploaded as a CI artifact
- MainDispatcherRule exists and is used by any test that touches coroutines (or is documented as ready if no coroutine test exists yet)
- No meaningless assertEquals(true, true) test has been added
- Deferrals in 6.5 are documented in the milestone Notes
- CI build job is still green on the PR

---

## Phase 7 — Quality Gates and Coverage Reporting

**Goal:** Establish automated code-quality checks that fit the project's scale: Android Lint,
one Kotlin static analyzer, and a coverage report — all running locally and in CI.
No coverage threshold is enforced in M1; the report is generated so the threshold
can be introduced meaningfully in M3/M4.

### 7.1 — Configure Android lint

- Configure Android Lint.
- Define the local command: ./gradlew lintDebug
- Run locally and resolve any blocking issues introduced by M1 code
- Decide: warnings as errors, or warnings as warnings?
Recommendation for M1: warnings only, no abortOnError. Tighten in M3 once
the codebase is stable. Blocking on every UnusedResource in a scaffolding
phase is friction without payoff.
- Configure the HTML report path if needed for CI artifact upload

### 7.2 — Choose and configure Kotlin static analysis

Pick one:

- **Option A:** Detekt (bugs, complexity, style — broader than ktlint)
- **Option B:** ktlint (style only — simpler, narrower)
Recommendation: Detekt. Lint already covers Android correctness; Detekt adds
Kotlin maintainability. Do not add both.

Then:

- Add the plugin to the version catalog and app/build.gradle.kts
- Create config/detekt/detekt.yml (or use the default ruleset — start with defaults)
- Configure the Gradle task (detekt for full, detektDebug for debug variant)
- Run locally: ./gradlew detekt
- Resolve any blocking issues introduced by M1 code
- Do not add a baseline.xml in M1 — it hides debt instead of fixing it.
If a rule can't be satisfied, disable that specific rule in detekt.yml with
a comment explaining why. Baselines are for legacy code, not new code.

### 7.3 — Configure coverage reporting

Choose JaCoCo or Kover:

- **Option A:** JaCoCo (mature, AGP-integrated, well-documented)
- **Option B:** Kover (JetBrains, Kotlin-first, cleaner Gradle DSL)

**Recommendation:** Kover. It's Kotlin-first, the DSL is smaller, and it handles
Compose-generated code more gracefully than JaCoCo (which requires lots of
@Generated filters). If you prefer the most-documented path, JaCoCo works fine.

Then:

- Add the plugin/configuration
- Define which production source sets count toward coverage
(usually app/src/main/java/**, excluding generated code, BuildConfig,
Compose previews, and the Application class)
- Generate the report locally (e.g., `./gradlew koverHtmlReport` or `./gradlew jacocoTestReport`)
- Do not enforce a coverage threshold — no minCoverage in the config.
The 70% PRD target belongs to M3/M4 when feature tests exist.

### 7.4 — Add quality checks to CI

- Append a `lint` job to `.github/workflows/ci.yml` 
  - `needs: build`
  - Steps: checkout, JDK setup, Gradle caching, `./gradlew lintDebug detekt`
  - Upload the lint HTML report as an artifact (`if: always()`)
- Append a `coverage` job to `.github/workflows/ci.yml`
  - `needs: test`
  - Steps: checkout, JDK setup, Gradle caching, coverage report generation,
  - artifact upload (`if: always()`)
- Confirm the lint job fails when lint finds a blocking issue
(temporarily add a known lint violation, push, verify red, revert)
- Confirm the coverage job produces a readable artifact
- Review the full workflow: 4 jobs (build, test, lint, coverage).
If it's getting hard to read, extract the JDK+Gradle setup into a
composite action (`.github/actions/setup/action.yml`). Otherwise leave inline.

### Exit Criteria:

- `./gradlew` lintDebug passes locally (warnings only, not errors)
- `./gradlew` detekt (or `ktlintCheck`) passes locally
- Coverage report generates locally and is readable
- The `lint` CI job passes on the PR
- The coverage CI job passes on the PR and uploads a report artifact
- All 4 CI jobs (build, test, lint, coverage) are green on the PR
- CI workflow file remains readable (~100 lines or less, or the setup step is extracted into a composite action)
- No coverage threshold is enforced — the report is generated but not gating
- Lint is not configured to fail on warnings in M1 — `abortOnError` is either false or explicitly configured to allow known warnings
- Only one Kotlin analyzer is configured (Detekt or ktlint, not both)
- CI build job is still green on the PR
---

## Phase 8 — Final Verification and Documentation

**Goal:** Verify the foundation is usable, reproducible, and documented before beginning M2.
This phase is verification and documentation — not implementation. The only
committed artifact is the README (and any deviations noted in the milestone).

### 8.1 — Perform a clean-build verification

- Run `./gradlew clean assembleDebug`.
- Run `./gradlew testDebugUnitTest`.
- `./gradlew` lintDebug passes
- `./gradlew` detekt (or ktlintCheck) passes
- Coverage report generates (no threshold required)
- Project launches on an emulator or device
- Repeat all of the above from a fresh clone (git clone <repo> /tmp/fresh && cd /tmp/fresh)
to prove reproducibility beyond your local working tree

### 8.2 — Verify architecture and behavior boundaries

- Confirm Search is the initial destination.
- Confirm all three screen shells are navigable.
- Confirm Hilt resolves the dependencies needed by the application.
- Confirm the domain layer does not depend on Android UI, Retrofit, Room, or Hilt.
- Confirm the data layer implements the domain repository contract.
- Confirm Room is intended for bookmarks only.
- Confirm search results and commit history are not presented as offline-capable or cached data.

### 8.3 — Verify CI

- All configured jobs (build, test, lint, coverage) execute as configured
- All required checks pass on the latest pushed commit to develop
- A deliberately failing check is visible and blocks a green workflow (if not already demonstrated in Phase 6/7, break a test on a throwaway  branch, verify red, delete the branch)
- Branch protection on main requires: build, test, lint, coverage
- CI badge URL is ready for the README (from the Actions workflow page)

### 8.4 — Complete the README

The README is the only committed artifact this phase. Sections to include:

- Project purpose and technology stack
(Kotlin, Jetpack Compose, Hilt, Retrofit, Room, Coroutines, Navigation Compose)
- Single-module architecture and package responsibilities 
(di/, presentation/, domain/, data/ — one line each)
- Dependency boundaries and data flow
(presentation → domain ← data; nothing in domain/ imports from data/ or presentation/)
- Bookmarks-only offline behavior
(Room stores bookmarks; search and commit history are online-only in M1)
- Build and test instructions
(./gradlew assembleDebug, ./gradlew testDebugUnitTest, ./gradlew lintDebug detekt)
- GitHub Actions status badge
- Main architectural decisions and trade-offs
(why single module, why Hilt over Koin, why Detekt over ktlint, why no bottom nav yet, why no coverage threshold yet)
- Features deliberately deferred to M2–M4
(search, commit retrieval, bookmark interactions, feature-specific tests, Compose UI tests, Room DAO tests, Espresso)

### 8.5 — Close M1

- Review the implementation against the TDD
- Resolve or explicitly document any remaining deviations
(in the milestone Notes, not the README — README is user-facing, deviations are internal)
- Confirm the M1 exit criteria are met:
  - App builds
  - App launches
  - Navigation between screen shells works
  - Hilt resolves the initial dependency graph
  - JVM test workflow is functional
  - CI quality gates pass
  - Architecture and constraints are documented
- Close the M1 milestone

### Exit Criteria

- All 8.1–8.5 items above are ticked
- README is complete and renders correctly on GitHub
- Fresh-clone build succeeds (proves reproducibility)
- All 4 CI jobs are green on main
- Domain-layer grep checks all return no matches
- M1 milestone is closed
- No new code was written this phase — the only committed change is the README

---
