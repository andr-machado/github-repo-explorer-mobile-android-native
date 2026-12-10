# Product Requirements Document: GitHub Repo Explorer

A mobile application for discovering and exploring GitHub repositories.

* **Team:** André Machado
* **Last Updated:** Tuesday, Sep 15, 2026

---

## Problem Alignment

Developers need a fast way to search GitHub repos, inspect commit history, and bookmark interesting projects—without being left with unclear behavior when network or API limitations occur.

## High Level Approach

A focused Android app that lets developers search public GitHub repositories, review their recent commit history, and bookmark the ones worth returning to. Bookmarks are stored locally so they remain available offline, while repository and commit data are retrieved from GitHub when network connectivity is available. GitHub's request limits and network problems are handled as normal parts of the experience—the user always understands what's happening and what to do next.

---

## Goals

### 1. Deliver the functional core experience
Enable users to:
* Search public GitHub repositories.
* View repository details and commit history.
* Locally bookmark repositories for later access.

**Success criteria:**
* All three core user journeys work end-to-end.
* No known path in the core flows results in an application crash.
* Bookmarked repositories remain accessible without a network connection.

### 2. Provide resilient behavior by default
Handle expected network and API failures gracefully, including:
* Offline/network connectivity failures.
* GitHub API rate limiting.
* Server/API errors.
* Empty search results.

**Success criteria:**
* Every known failure category maps to an explicit application/UI state.
* The user receives clear feedback and an appropriate recovery action where applicable.
* Local bookmarks remain usable when the network is unavailable.

### 3. Demonstrate production-oriented engineering quality
Build the application using a clear separation of responsibilities and independently testable components.

**Success criteria:**
* ViewModels, Use Cases, and Room DAOs have automated tests covering their critical behavior.
* A minimum target of 70% line coverage is achieved across the defined test scope.
* Tests execute automatically in CI on every push and pull request.
* The codebase maintains clear boundaries between presentation, domain, and data concerns.

### 4. Demonstrate practical Android architecture and tooling
Use the project to demonstrate practical knowledge of:
* Jetpack Compose
* MVVM
* Coroutines and Flow
* Retrofit
* Room
* Dependency Injection
* Automated testing
* GitHub Actions / CI

**Success criteria:**
* Architectural decisions are documented.
* Dependencies flow through defined architectural boundaries.
* Important technical decisions have a documented rationale.

### 5. Make the project easy to evaluate
The GitHub repository should communicate the project's purpose, architecture, technical decisions, and engineering quality quickly.

**Success criteria:**
* README explains the problem, features, architecture, and technology choices.
* Architecture diagram is included.
* Screenshots or short demonstrations show the core flows.
* CI status and test information are visible.
* Important architectural decisions are documented.
* A reviewer can understand the project's purpose and implementation approach within approximately five minutes.

---

## Non-goals

### 1. GitHub authentication or user accounts
The application will use GitHub's public API without requiring users to authenticate.

**Why:** Authentication introduces OAuth, credential/token management, authenticated API flows, and additional security concerns that do not materially contribute to the project's primary architectural and testing objectives.

### 2. GitHub star/unstar functionality
The application will not modify a user's GitHub stars.

**Why:** Local bookmarking provides the persistence and offline-storage use case required by the project without introducing authenticated GitHub functionality.

### 3. Social or collaborative features
The application will not support:
* Comments
* Sharing
* Following
* Social feeds
* Collaboration

**Why:** These features expand the product surface without strengthening the project's primary engineering objectives.

### 4. Custom backend or cloud synchronization
The application will not introduce a custom backend, cloud database, or bookmark synchronization service.

**Why:** The project is intentionally Android-focused and should demonstrate client-side architecture rather than backend development.

### 5. Comprehensive GitHub API coverage
The application will implement only the GitHub API endpoints required by the defined user journeys.

**Why:** The objective is to demonstrate engineering quality around a focused feature set rather than reproduce the functionality of the GitHub application.

### 6. Advanced GitHub features
The application will not implement:
* Issues
* Pull requests
* Notifications
* Releases
* Following
* Other authenticated GitHub functionality

**Why:** These features are outside the project's core scope and would increase implementation and testing costs without materially improving the intended portfolio demonstration.

### 7. Play Store release or marketing website
The project will not target a production Play Store launch or require a dedicated marketing website.

**Why:** The primary deliverable is a high-quality public GitHub repository. Documentation, demonstrations, tests, CI, and architecture are higher-value deliverables for this portfolio project.

### 8. Full Gradle multi-module architecture from the beginning
The project will not require an extensive Gradle multi-module decomposition during the initial implementation.

**Why:** The goal is to demonstrate appropriate separation of concerns and testability without introducing architectural complexity before it provides measurable value. Multi-module decomposition may be introduced later when justified by the project's growth.

---

## Solution Alignment

### Perimeter
The solution is a focused, single-user Android app for searching public GitHub repositories, inspecting their commit history, and locally bookmarking repositories.

The app is client-only and unauthenticated. Bookmarked repositories remain available offline; network-dependent GitHub content requires connectivity.

Anything outside this boundary is out of scope.

### Key Features

1. **Repository Search**  
   Search public GitHub repositories by keyword and browse paginated results.  
   *Delivery:* Ships as the first complete vertical slice of the application.

2. **Repository & Commit History**  
   Open a repository from search results and inspect its recent commit activity.  
   *Delivery:* Extends the repository search experience and can be implemented and tested independently once repository navigation exists.

3. **Bookmarks**  
   Save repositories locally and view them from a dedicated screen. Bookmarked repositories remain available when the device is offline.  
   *Delivery:* Adds a local persistence workflow and can be developed independently from the remote search flow once repository data is available.

### Cross-Cutting Capabilities

1. **Resilient States & Feedback**  
   Provide a consistent approach to representing and presenting:
    * Loading
    * Empty results
    * Network/offline errors
    * GitHub API errors
    * Rate limiting  
      These states apply consistently across all network-dependent features.  
      *Delivery:* Introduced with the first feature and extended as additional features are implemented.

2. **Automated Testing & CI**  
   Maintain automated tests for ViewModels, Use Cases, repositories where appropriate, and Room DAOs. Tests run automatically in CI on every push and pull request.  
   *Delivery:* Testing grows alongside each feature and is not treated as a separate implementation phase.

---

## Key Flows

### Primary Journey
Search → Results → Repository Detail → Commit History → Bookmark → Bookmarks → Reopen Repository

### Journey Narrative
The user opens the app and lands on Search. They enter a repository keyword and submit the search. The app loads the results and presents the available repositories with appropriate loading, empty, and error states.

The user selects a repository to open its details and recent commit history. From the repository view, the user can save the repository to a local bookmark list.

Later, the user can open Bookmarks and see their saved repositories even without a network connection. The bookmark itself remains available offline, while repository details and commit history require network connectivity.

### Edge Behavior
The application uses a consistent approach to loading, empty, network, offline, API, and rate-limit states across all screens.

| Situation | What the user sees |
| :--- | :--- |
| **Still loading** | Skeleton rows rather than a full-screen spinner |
| **Empty results** | Friendly empty state reflecting the search query |
| **Network error** | Inline error with a Retry action |
| **Offline** | Offline indicator; Bookmarks remain accessible, while network-dependent content is unavailable |
| **API/server
### Search Behavior
Search requests should not be triggered excessively while the user is entering a query. The implementation may debounce search input before invoking the GitHub API and should avoid requests for invalid or empty queries.

---

## Key Logic

### 1. State
* Every screen resolves to exactly one primary state: Loading, Success, Empty, Error, Offline, or RateLimited.
* Failure states replace the content area with a clear message and a Retry action where retry is applicable.
* Retry re-attempts only the failed action and does not reload unrelated screen content.
* Offline and rate-limit conditions may also be surfaced as contextual indicators when locally available content remains usable.

### 2. Data
* The network is the only source of repository and commit data; previously viewed API responses are not cached or served offline.
* Local storage is used exclusively for bookmarks.
* The same user action must not trigger multiple concurrent requests for the same resource.

### 3. Search
* Search input is debounced before triggering API requests, with an initial implementation target of 300ms.
* Queries require at least 3 characters before a network request is issued.
* When a new valid debounced query is issued, any previous in-flight search request is cancelled.
* Results are paginated and deduplicated by repository owner/name.
* Search is disabled while offline and provides an explanatory message.

### 4. Bookmarks
* A repository is bookmarked at most once, keyed by owner/name.
* Bookmark toggling is local-only, immediate, and works offline.
* Removing a bookmark deletes only the corresponding local entry.
* The Bookmarks screen is fully usable offline.

### 5. Network & Errors
* Every failure maps to a known, typed application error; raw exceptions are never presented directly to the user.
* Rate limits are represented as a first-class state rather than a generic error.
* The app never automatically retries a rate-limited request.
* No stale API data is shown; a failed network fetch results in an explicit error state.

### 6. User Feedback
* No operation may remain indefinitely in a loading state; network operations eventually resolve, fail, or are cancelled with an appropriate UI state.
* Every error message communicates both what happened and what the user can do.
* Offline and rate-limited conditions are clearly visible and provide an appropriate recovery or alternative action where applicable.

---

## Launch Plan

### Key Milestones

#### M1 — Foundations
Establish the project skeleton: Jetpack Compose, navigation, dependency injection, architecture/package structure, and test infrastructure. Configure CI to build the project and execute the test suite.

The app launches to an empty Search screen.

*Demo:* The app builds, launches, and the CI pipeline passes.

**Exit criteria:**
* Project builds successfully.
* App launches without crashes.
* Navigation and DI infrastructure are wired.
* Test framework is configured.
* CI successfully builds and runs tests.

#### M2 — Search (MVP)
Implement keyword search against the public GitHub API, including a minimum three-character query, debounced input, cancellation of superseded requests, pagination, result deduplication, and the defined loading, success, empty, error, offline, and rate-limit behavior.

*Demo:* Search for a real keyword, browse results, and trigger an error/rate-limit state to demonstrate the corresponding feedback.

**Exit criteria:**
* Search is a complete, shippable vertical slice.
* Search behavior follows the defined debounce, cancellation, pagination, and deduplication rules.
* ViewModel and Use Case tests cover critical behavior.
* CI passes.

#### M3 — Repository Detail & Commit History
Allow users to open a repository from search results and view its relevant repository information and recent commit history, with appropriate loading and failure states.

*Demo:* Search for a repository, open it, and view its recent commits.

**Exit criteria:**
* Repository detail and commit history are complete.
* Applicable resilience states are implemented.
* ViewModel and Use Case tests cover critical behavior.
* CI passes.

#### M4 — Bookmarks
Allow users to save repositories locally, view them on a dedicated Bookmarks screen, remove bookmarks, and use the Bookmarks screen without network connectivity.

*Demo:* Bookmark a repository, restart the app, enable airplane mode, and verify that the bookmark remains available.

**Exit criteria:**
* Bookmarks persist across app restarts.
* Bookmarking and removal work offline.
* Duplicate bookmarks are prevented.
* DAO tests cover critical persistence behavior.
* Bookmarks screen is fully usable offline.
* CI passes.

#### M5 — Resilience, Quality & Documentation
Perform a cross-feature resilience and quality pass. Verify consistent state and feedback behavior, complete remaining test coverage, document architecture and key technical decisions, and finalize the GitHub repository presentation.

*Demo:* Green CI pipeline, representative error/offline scenarios, and a README that allows a reviewer to understand the project within approximately five minutes.

**Exit criteria:**
* All applicable screens follow consistent state and feedback conventions.
* Known failure paths map to typed application errors and defined UI states.
* Critical ViewModel, Use Case, and DAO behavior is covered by automated tests.
* CI runs successfully on every push and pull request.
* README and architecture documentation are complete.
* No known critical crashes remain in the defined user journeys.

---

## Appendix

### Changelog

| DATE | DESCRIPTION |
| :--- | :--- |
| | |

### FAQs

* **What is GitHub Repo Explorer?**  
  A focused Android app that lets developers search public GitHub repositories, inspect their recent commit history, and bookmark the ones worth returning to.

* **Who is it for?**  
  Primarily developers who want a lightweight exploration tool, and secondarily engineers or reviewers evaluating the project's Android architecture, resilience, and testing practices.

* **Why build it at all?**  
  It solves a small, real developer workflow problem while serving as a demonstration of Android architecture, resilience, and automated testing. The portfolio value is a first-class goal, not a side effect.

* **What's in scope?**  
  Search, repository detail with commit history, local bookmarks, and consistent handling of loading, empty, error, offline, and rate-limited states. Bookmarks remain accessible offline; repository and commit data require network connectivity.

* **What's out of scope?**  
  Authentication, starring, social features, issues, pull requests, notifications, a custom backend, cloud sync, and a Play Store release. Each is excluded for a specific reason documented in the Non-Goals section.

* **Do I need a GitHub account or API key?**  
  No. The app uses GitHub's public API without authentication.

* **Does it work offline?**  
  Bookmarks do—they're stored locally and remain fully accessible without a connection. Repository and commit data require connectivity; the app does not cache or serve previously fetched API responses.

* **What happens when the network fails or GitHub rate-limits me?**  
  Every known failure maps to a clear, typed UI state with an explanation and, where applicable, a Retry action. Rate limits get their own dedicated state with reset information. The app never crashes or leaves you staring at an infinite spinner.

* **Why should I trust the code quality?**  
  The project has automated tests for ViewModels, Use Cases, and Room DAOs, running in CI on every push and pull request. Architectural boundaries and key decisions are documented.

* **Why isn't it multi-module?**  
  Because premature modularity adds complexity without proving anything extra. Clean separation of concerns and testability come first; modules can follow if the project grows.

* **How do I evaluate it quickly?**  
  Read the README (≈5 minutes), check the CI badge and test suite, and run the app. Try a search, interrupt connectivity, and use Airplane Mode to observe the resilience behavior described above.