# Technical Design Document: GitHub Repo Explorer

A mobile application for discovering and exploring GitHub repositories.

* **Team:** André Machado
* **Last Updated:** Thursday, Dec 17, 2026

---

## 1. Overview

GitHub Repo Explorer is a single-module Android application that lets developers search public GitHub repositories, inspect recent commit history, and bookmark repositories for offline access. It is unauthenticated, client-only, and built around a single primary journey: Search → Results → Detail → Commits → Bookmark → Bookmarks. Every screen resolves to exactly one typed state (Loading, Success, Empty, Error, Offline, RateLimited), and every failure maps to a clear user-facing message with a recovery action. Bookmark data lives in Room; repository and commit data come exclusively from the GitHub public API.

---

## 2. User Story

1. As a developer, I want to search for a repository by keyword, open it, review its recent commits, and bookmark it—so that I can return to interesting projects later, even without a connection.

---

## 3. Architecture

MVVM + selective Clean Architecture principles.

### Package Structure

```text
├── di/
│   ├── NetworkModule.kt
│   ├── DatabaseModule.kt
│   └── RepositoryModule.kt
│
├── presentation/
│   ├── search/
│   │   ├── SearchScreen.kt
│   │   └── SearchViewModel.kt
│   │
│   ├── repository/
│   │   ├── RepositoryDetailScreen.kt
│   │   └── RepositoryDetailViewModel.kt
│   │
│   └── bookmarks/
│       ├── BookmarksScreen.kt
│       └── BookmarksViewModel.kt
│
├── domain/
│   ├── error/
│   │   ├── Result.kt          
│   │   ├── RootError.kt       
│   │   └── DataError.kt
│   │
│   ├── model/
│   │   ├── Repo.kt
│   │   ├── Commit.kt
│   │   └── RepoDetail.kt
│   │
│   ├── repository/
│   │   └── RepoRepository.kt
│   │
│   └── usecase/
│       ├── SearchReposUseCase.kt
│       ├── GetCommitHistoryUseCase.kt
│       ├── BookmarkRepoUseCase.kt
│       └── GetBookmarksUseCase.kt
│
└── data/
    ├── repository/
    │   └── RepoRepositoryImpl.kt
    │
    ├── remote/
    │   ├── GithubApi.kt
    │   │
    │   ├── interceptor/
    │   │   └── GithubHeaderInterceptor.kt 
    │   │ 
    │   └── dto/
    │       ├── GithubRepositoryDto.kt
    │       └── GithubCommitDto.kt
    │
    ├── local/
    │   ├── BookmarkDao.kt
    │   └── RepoEntity.kt
    │
    └── mapper/
        └── RepoMapper.kt
```

### Dependency Direction

```text
UI
↓
ViewModel
↓
Use Case
↓
Repository Interface
↑
Repository Implementation
↓
Data Sources
├── GitHub API
└── Room
```

The domain layer depends on abstractions rather than concrete data-layer implementations. Concrete implementations are provided by the DI configuration. Concrete bindings are described in §8 Dependency Injection.

### Dependency Graph

```text
SearchViewModel
      ↓
SearchReposUseCase
      ↓
Repository
      ↓
GitHubRemoteDataSource
      ↓
GitHubApi
      ↓
Retrofit



BookmarksViewModel
      ↓
Bookmark Use Cases
      ↓
Repository
      ↓
BookmarkLocalDataSource
      ↓
BookmarkDao
      ↓
Room
```

---

## 4. Domain Layer

### Domain Models

```kotlin
data class Repo(
    val id: Long,
    val owner: String,
    val repoName: String,
    val avatarUrl: String,
    val stars: Int,
    val isBookmarked: Boolean = false
)

data class RepoDetail(
    val id: Long,
    val owner: String,
    val repoName: String,
    val stars: Int,
    val watchers: Int,
    val forks: Int,
    val avatarUrl: String,
    val about: String?,
    val isBookmarked: Boolean = false
)

data class Commit(
    val sha: String,
    val message: String,
    val authorName: String,
    val authorAvatarUrl: String?,
    val date: String
)
```

### Error Handling
#### 1. Error Model — DataError Hierarchy (Single Source of Truth)

The domain represents expected operation failures using a typed `AppResult` and a sealed `DataError` hierarchy. This keeps the domain independent of Retrofit, Room, HTTP, and other implementation details.

```kotlin
sealed interface AppResult<out D, out E : RootError> {
    data class Success<out D, out E : RootError>(
        val data: D
    ) : AppResult<D, E>
    data class Error<out D, out E : RootError>(
        val error: E
    ) : AppResult<D, E> 
}
```

`AppResult` has two outcomes:

* `Success` contains the requested domain data.
* `Error` contains a typed `RootError`.

Expected failures are part of the operation's result rather than raw exceptions.

#### Hierarchy:

```text
RootError
└── DataError
    ├── Network
    │   ├── RequestTimeout
    │   ├── NoInternet
    │   └── Unknown
    │
    ├── Remote
    │   ├── TooManyRequests(resetTimeEpochSeconds)
    │   ├── ServerError
    │   └── NotFound
    │
    └── Local
        ├── DiskFull
        └── NotFound
```
```kotlin
sealed interface DataError : RootError {

    sealed interface Network : DataError {
        data object RequestTimeout : Network
        data object NoInternet : Network
        data object Unknown : Network
    }

    sealed interface Remote : DataError {
        data class TooManyRequests(
            val resetTimeEpochSeconds: Long? = null
        ) : Remote
        data object ServerError : Remote
        data object NotFound : Remote
    }

    sealed interface Local : DataError {
        data object DiskFull : Local
        data object NotFound : Local
    }
}
```

#### 2. Error Categories

**Network** — failures at the transport/connectivity level.

| Error | Meaning |
| --- | --- |
| `RequestTimeout` | The network request exceeded the configured timeout. |
| `NoInternet` | The device has no available network connection. |
| `Unknown` | An unexpected network failure that cannot be classified further. |

**Remote** — failures returned by or encountered while processing the GitHub API response.


| Error | Meaning |
| --- | --- |
| TooManyRequests | GitHub rate limiting prevents the request from completing. The optional reset timestamp is preserved when available. |
| ServerError | GitHub returned a server-side failure. |
| NotFound | The requested GitHub resource does not exist. |

**Local** — failures accessing locally persisted bookmark data.

| Error | Meaning |
| --- | --- |
| DiskFull | The device cannot persist the requested data because storage is unavailable. |
| NotFound | The requested local bookmark does not exist. |

These categories are referenced by name throughout the screen error tables in §7.

#### 3. Error Mapping

**Data Source → Domain**

Implementation-specific failures are converted into `DataError` at the data boundary before reaching the domain layer.

```text
Data Source
    ↓
Raw exception / HTTP response
    ↓
Error mapping
    ↓
DataError
    ↓
Use Case
```

Representative mappings:

```text
GitHub API
    ↓
HTTP 429 / rate-limit response
    ↓
DataError.Remote.TooManyRequests(resetTimeEpochSeconds)
    ↓
Result.Error


Network
    ↓
No connectivity
    ↓
DataError.Network.NoInternet
    ↓
Result.Error


Room / DAO
    ↓
Database exception
    ↓
DataError.Local.DiskFull
    ↓
Result.Error
```

#### 4. Error Handling Rules

1. Raw Retrofit, HTTP, Room, and framework exceptions do not cross into the domain layer.

2. Expected failures are represented using typed `RootError` / `DataError` values.

3. Data-source-specific failures are mapped to `DataError` at the data boundary.

4. Rate-limit failures preserve the reset timestamp when it is available.

5. Rate-limited requests are never automatically retried.

6. The ViewModel maps domain errors to the appropriate UI state (see §7).

7. Retry re-executes only the operation that produced the failure.

8. `DataError` contains no UI strings; the presentation layer defines the user-facing copy.

9. `DataError` types must remain independent of Retrofit, Room, and Compose implementation details.

10. Adding a new error type requires a corresponding decision for how that error is represented in the UI (see §7).

11. Offline availability applies to bookmarks only; repository and commit data require network connectivity.

12. Room is not part of the network failure flow—bookmarks remain unaffected by network failures.

## 5. Data Layer

### Data Sources


| Source | Responsibility | Offline |
| --- | --- | --- |
| GitHub API | Repository and commit data | No |
| Room | Local bookmarks | Yes |

### GitHub API Contract
* **Base URL:** `https://api.github.com`
* **Authentication:** The app uses the public GitHub REST API without user authentication. No `Authorization` header is sent.

#### Endpoints
* **Search repositories:** `GET /search/repositories`
  - Parameters: `q`, `page`, `per_page`
* **Get repository commits:** `GET /repos/{owner}/{repo}/commits`
  - Parameters: `page`, `per_page`

#### Request Headers

All outbound GitHub API requests pass through an OkHttp application
interceptor chain configured in `NetworkModule`:

| Header | Value                         | Purpose |
| --- |-------------------------------| --- |
| `Accept` | `application/vnd.github+json` | Expected response format |
| `X-GitHub-Api-Version` | `V3` | API version |
| `User-Agent` | `github-repo-explorer/0.1`    | Required by GitHub API |

Application interceptors are used because the header injection applies to
every call regardless of Retrofit method or endpoint.

#### Response Headers

| Header | Purpose |
| --- | --- |
| `X-RateLimit-Limit` | Rate-limit ceiling |
| `X-RateLimit-Remaining` | Remaining requests |
| `X-RateLimit-Reset` | Rate-limit reset time |
| `Retry-After` | Retry delay, when provided |

#### Rate-Limit Header Capture

Rate-limit metadata is **not** captured by an interceptor. Retrofit
methods return `Response<Dto>` rather than bare `Dto`, and the data
source inspects `Response.headers()` and `Response.code()` directly
when mapping failures to `DataError`.

This keeps the header-injection interceptor stateless and side-effect
free, and keeps rate-limit handling co-located with the error mapping
that consumes it.

#### HTTP Status Handling

| Status | Application behavior |
| :--- | :--- |
| `200` | Parse response |
| `403` / `429` + rate-limit information | `RateLimited` |
| `4xx` | Typed API error |
| `5xx` | Server error |
| Network failure | Network error |

### Room Schema

```kotlin
@Entity(tableName = "bookmarks")
data class RepoEntity(
    @PrimaryKey val id: Long,
    val owner: String,
    val repoName: String,
    val avatarUrl: String,
    val stars: Int,
    val about: String?,
    val bookmarkedAt: Long = System.currentTimeMillis()
)
```

### DAO Specification

```kotlin
@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY bookmarkedAt DESC")
    fun getBookmarks(): Flow<List<RepoEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE id = :repoId)")
    fun isBookmarked(repoId: Long): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: RepoEntity)

    @Query("DELETE FROM bookmarks WHERE id = :repoId")
    suspend fun deleteBookmark(repoId: Long) 
}
```

### Repository Responsibilities

The Repository provides the domain/application layer with a stable interface for accessing application data while hiding the implementation details of the underlying data sources.

**Responsibilities:**
* Expose application-level operations for repository search, commit history, and bookmarks.
* Coordinate access to the appropriate data source:
    * GitHub API for repository and commit data.
    * Room for local bookmark data.
* Hide Retrofit, Room, DAOs, DTOs, and database entities from the domain layer.
* Map data-layer models into domain models before returning them to the domain layer.
* Translate data-source failures into typed application/domain errors.
* Expose asynchronous operations using Kotlin Coroutines and Flows where appropriate.
* Preserve the application's data ownership rules: repository and commit data come from GitHub, while bookmarks are stored locally and remain available offline.

**Data Source Mapping:**

| Operation | Data Source |
| :--- | :--- |
| Search repositories | GitHub API |
| Get commit history | GitHub API |
| Add bookmark | Room |
| Remove bookmark | Room |
| Get bookmarks | Room |

**Not Responsibilities:**
The Repository does not:
* Manage Compose UI state or UI events.
* Decide how errors are presented to the user.
* Perform navigation.
* Contain screen-specific presentation logic.
* Act as a general cache for GitHub responses.
* Expose Retrofit DTOs or Room entities to the domain layer.

### Data Flow

```text
Use Case
↓
Repository Interface
↓
Repository Implementation
├── GitHub Remote Data Source
│      └── Retrofit
│
└── Bookmark Local Data Source
       └── Room DAO
```

The Repository therefore acts as the application's data-access boundary, while the Use Cases remain independent of the specific data-source technologies.

---

## 6. Flows

### General Application Flow

```text
[ User ]
│
▼
[ UI ]
│
▼
[ ViewModel ]
│
▼
[ Use Case ]
│
▼
[ Repository ]
│
├───────────────────────────┐
▼                           ▼
[ GitHub API ]                 [ Room ]
```

### Repository Search Flow

```text
[ User ]
│  keyword
▼
[ UI ]
│
▼
[ ViewModel ]
│  debounced query
▼
[ Use Case ]
│
▼
[ Repository ]
│
▼
[ GitHub API ]
│  repositories
▼
[ Repository ]
│
▼
[ Use Case ]
│
▼
[ ViewModel ]
│  results
▼
[ UI ]
```

### Commit History Flow

```text
[ User ]
│  opens repository
▼
[ UI ]
│
▼
[ ViewModel ]
│
▼
[ Use Case ]
│
▼
[ Repository ]
│
▼
[ GitHub API ]
│  repository + commits
▼
[ Repository ]
│
▼
[ Use Case ]
│
▼
[ ViewModel ]
│  details + commits
▼
[ UI ]
```

### Bookmark Flow

```text
[ User ]
│  toggles bookmark
▼
[ UI ]
│
▼
[ ViewModel ]
│
▼
[ Use Case ]
│
▼
[ Repository ]
│
▼
[ Room ]



[ Room ]
│  bookmarks
▼
[ Repository ]
│
▼
[ Use Case ]
│
▼
[ ViewModel ]
│  bookmarks
▼
[ UI ]
```

**Note:** Bookmark writes go to Room only. Bookmark reads come from Room only. The GitHub API is not involved in this flow.

### Error Flow

```text
[ GitHub API ]
│  failure
▼
[ Repository ]
│
▼
[ Use Case ]
│
▼
[ ViewModel ]
│  error state
▼
[ UI ]
│
▼
[ User ]
│  retry
▼
[ ViewModel ]
│
▼
[ Use Case ]
│
▼
[ Repository ]
│
▼
[ GitHub API ]
```

**Note:** Retry re-runs only the failed flow. Room is not part of this flow.

---

## 7. Presentation Layer

The UI uses Jetpack Compose with Material 3 and supports light and dark themes.

### UI State Model

The UI is driven by observable state exposed by each ViewModel. The ViewModel exposes a single immutable screen state representing all information required to render the screen.

#### Primary States

| State | Meaning | UI behavior |
| :--- | :--- | :--- |
| `Loading` | An operation is in progress | Show skeleton/loading content |
| `Success` | Data was loaded successfully | Display the requested content |
| `Empty` | The operation succeeded but returned no content | Show an empty state with relevant context |
| `Error` | The operation failed with a known application error | Show an explanation and Retry when applicable |
| `Offline` | The requested operation requires network connectivity | Explain that connectivity is required |
| `RateLimited` | GitHub rejected the request because of a rate limit | Show rate-limit information and reset time |

### Screen States

The primary states above are realized per screen as follows.

#### Search Screen

* **Applicable states:** `Loading`, `Success`, `Empty`, `Error`, `Offline`, `RateLimited`

```kotlin
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object InitialLoading : SearchUiState
    data class Success(
        val repos: List<Repo>,
        val isPaging: Boolean = false,
        val pagingError: String? = null,
        val endOfPaginationReached: Boolean = false
) : SearchUiState
    data object Empty : SearchUiState
    data class Error(val message: String, val canRetry: Boolean = true) : SearchUiState
    data object Offline : SearchUiState
    data class RateLimited(val resetTimeFormatted: String) : SearchUiState
}
```

#### Repository Detail Screen

* **Applicable states:** `Loading`, `Success`, `Error`, `Offline`, `RateLimited`

```kotlin
sealed interface RepositoryDetailUiState {
    data object Loading : RepositoryDetailUiState
    data class Success(
        val detail: RepoDetail,
        val commits: List<Commit>,
        val isLoadingCommits: Boolean = false
) : RepositoryDetailUiState
    data class Error(val message: String, val canRetry: Boolean = true) : RepositoryDetailUiState
    data object Offline : RepositoryDetailUiState
    data class RateLimited(val resetTimeFormatted: String) : RepositoryDetailUiState
}
```

#### Bookmarks Screen

* **Applicable states:** `Loading`, `Success`, `Empty`, `Error`

```kotlin
sealed interface BookmarksUiState {
    data object Loading : BookmarksUiState
    data class Success(val bookmarks: List<Repo>) : BookmarksUiState
    data object Empty : BookmarksUiState
    data class Error(val message: String) : BookmarksUiState
}
```

### Screen-Specific Errors

#### Search

Search depends exclusively on the GitHub API and cannot display previously fetched repository data when offline.

| Domain error | UI state    | UI behavior |
| :--- |:------------| :--- |
| `Network.NoInternet` |  `Offline`   | Explain that search requires an internet connection |
| `Network.RequestTimeout` | `Error`       | Show timeout message + Retry |
| `Network.Unknown` | `Error`       | Show network error + Retry |
| `Remote.TooManyRequests` | `RateLimited` | Show rate-limit message and reset time |
| `Remote.ServerError` | `Error`       | Show server error + Retry |
| `Remote.NotFound` | `Error`       | Show resource-not-found error when applicable |

#### Repository Detail

Repository detail and commit history are retrieved from GitHub and are not available offline.

| Domain error | UI state | UI behavior |
| :--- | :--- | :--- |
| `Network.NoInternet` | `Offline` | Explain that repository data requires a connection |
| `Network.RequestTimeout` | `Error` | Show timeout message + Retry |
| `Network.Unknown` | `Error` | Show network error + Retry |
| `Remote.TooManyRequests` | `RateLimited` | Show rate-limit message and reset time |
| `Remote.ServerError` | `Error` | Show server error + Retry |
| `Remote.NotFound` | `Error` | Show that the repository or requested resource was not found |
| `Local.DiskFull` | `Error` | Explain that the bookmark could not be saved |

#### Bookmarks

Bookmarks are stored locally and remain available offline. The Bookmarks screen does not depend on the GitHub API to display saved bookmarks.

| Domain error | UI state | UI behavior |
| :--- | :--- | :--- |
| `Local.DiskFull` | `Error` | Explain that the bookmark could not be saved |
| `Local.NotFound` | `Error` or operation-specific handling | Handle the missing bookmark without affecting other saved entries |
| `Network.*` | Not applicable | Bookmark storage does not require network connectivity |
| `Remote.*` | Not applicable | Bookmark storage does not require the GitHub API |

### State Restoration and Process Death

The screen states above are exposed by each ViewModel and survive configuration changes (such as rotation) as long as the ViewModel is retained. Process death, however, discards ViewModels and in-memory state, so the presentation layer distinguishes between state that must be restored and state that can be safely re-fetched.

#### State That Must Be Restored
Small pieces of user input are considered worth preserving, because losing them is disruptive and they are cheap to store:
* The current search query, so the user returns to the same search context.
* Other small, transient user input, such as the current text field contents or an in-progress filter selection.

This state is held in the ViewModel and written to `SavedStateHandle`, which the Android framework persists across both configuration changes and process death.

#### State That Does Not Need Restoration
Bulk, derivable content is intentionally not restored:
* Search results.
* Repository detail data and commit history.

These can be re-fetched from the GitHub API, so the ViewModel re-requests them on recreation and re-enters the appropriate state (typically `Loading` followed by `Success`, `Empty`, `Error`, `Offline`, or `RateLimited`). Persisting this data would add complexity and storage for little benefit, and could show stale content.

#### Locally Persisted Data
Bookmarks are persisted in Room and remain available independently of process lifetime:
* They survive process death and full app restarts.
* They do not depend on the network or the GitHub API, as described in the Bookmarks screen state.
* The Bookmarks screen therefore restores from local storage and reflects the same Loading, Success, Empty, or Error states on every launch.

#### Restoration Mechanism
* `SavedStateHandle` — used by ViewModels to store and restore relevant UI state, including the current search query and other small user inputs. This covers both configuration changes and process death.
* `rememberSaveable` — used for Compose-owned UI state that is not hoisted into the ViewModel but should still survive recreation, such as transient scroll position or a dialog's visibility flag.

State that is neither user input nor locally persisted (for example, search results and commit history) is deliberately re-fetched rather than restored, keeping the restoration surface small and predictable.

### UI Events

UI events represent user actions emitted by the Compose UI and handled by the corresponding ViewModel. The UI does not contain business logic; it only reports user interactions.

#### Search

```kotlin
sealed interface SearchUiEvent {
    data class OnQueryChanged(val query: String) : SearchUiEvent
    data object OnLoadNextPage : SearchUiEvent
    data class OnBookmarkToggled(val repo: Repo) : SearchUiEvent
    data object OnRetry : SearchUiEvent
}
```

* `OnQueryChanged` — updates the search query and triggers the search flow according to the defined debounce and validation rules.
* `OnLoadNextPage` — requests the next page of search results.
* `OnBookmarkToggled` — adds or removes the selected repository from local bookmarks.
* `OnRetry` — retries the operation that previously failed.

#### Repository Detail

```kotlin
sealed interface RepositoryDetailUiEvent {
    data object OnToggleBookmark : RepositoryDetailUiEvent
    data object OnRetry : RepositoryDetailUiEvent
}
```

* `OnToggleBookmark` — adds or removes the displayed repository from local bookmarks.
* `OnRetry` — retries the failed repository or commit-history operation.

### State Rules

* The ViewModel is responsible for exposing the state consumed by Compose.
* UI state lives in ViewModel while the process exists.
* Important small UI inputs can use `SavedStateHandle` / `rememberSaveable`.
* Compose renders the current state and does not perform business logic or data fetching.
* A state transition represents the result of a user action or data operation.
* Retry re-executes only the operation that produced the failure.
* Raw exceptions are never exposed directly to the UI.
* Offline availability applies to bookmarks only; repository and commit data require network connectivity.
* Rate-limited operations do not automatically retry.
* Bookmarks are persisted in Room.
* Search results are intentionally not persisted.

### Conceptual Flow

```text 
User Action
↓
ViewModel
↓
Use Case
↓
Repository
↓
Data Source
↓
Result / Typed Error
↓
ViewModel
↓
UiState
↓
Compose UI
```

---

## 8. Dependency Injection

The application uses dependency injection to centralize dependency construction, keep architectural layers loosely coupled, and make components straightforward to unit test.

### Framework

Hilt is used as the dependency injection framework.

Constructor injection is preferred whenever a class can receive its dependencies directly. DI modules are used when dependencies must be constructed or when an interface needs to be bound to a concrete implementation.

### Main Dependencies

| Consumer | Dependency |
| :--- | :--- |
| `SearchViewModel` | `SearchReposUseCase` |
| `RepositoryDetailViewModel` | `GetCommitHistoryUseCase` |
| `BookmarksViewModel` | Bookmark-related Use Cases |
| Use Cases | Repository interface |
| Repository implementation | Remote/local data sources |
| Remote data source | `GitHubApi` |
| Local data source | `BookmarkDao` |
| `BookmarkDao` | Room database |

### DI Responsibilities

```text
Use Cases
├── SearchReposUseCase.kt
├── GetReposCommitsUseCase.kt
├── BookmarkRepoUseCase.kt
└── GetBookmarksUseCase.kt
```

The DI configuration is responsible for:
* Constructing infrastructure dependencies such as Retrofit and Room.
* Providing API and DAO dependencies.
* Binding repository interfaces to their concrete implementations.
* Providing dependencies required by Use Cases and ViewModels.
* Keeping object construction outside the classes that consume those dependencies.

Application classes remain responsible for using their dependencies, not for constructing the dependency graph.

---

## 9. Testing Strategy

Testing is treated as part of feature development rather than a separate phase. Each feature should include the automated tests required to validate its application logic and important failure paths.

The strategy prioritizes behavioral coverage of critical application paths over maximizing the number of tests or achieving a specific coverage percentage.

Production dependencies are provided through DI, while unit tests provide test doubles directly through constructors.

**Production:**

ViewModel → Use Case → Real Repository

**Test:**
ViewModel → Use Case → Fake/Mock Repository

Unit tests do not require the production DI graph when the class under test can receive its dependencies through constructors.

### Testing Objectives

The test suite should provide confidence that:
* Application and business rules behave as defined by the PRD.
* ViewModels correctly translate user actions and operation results into UI states.
* Use Cases execute the expected application logic.
* Repository and data-layer boundaries correctly handle data and failures.
* Bookmarks persist correctly and remain usable offline.
* Network, server, and rate-limit failures are converted into defined application errors.
* Critical behavior is automatically verified in CI.

### Test Levels

| Level | Scope | Approach |
| :--- | :--- | :--- |
| Unit | ViewModels | Automated |
| Unit | Use Cases | Automated |
| Unit | Mappers and error mapping | Automated |
| Integration | Room DAOs | Automated with an in-memory database |
| Integration | Repository/data-source behavior | Automated where integration behavior is important |
| UI | Critical end-to-end flows | Limited automated coverage and manual verification |
| Exploratory | Resilience and real-device behavior | Manual |

### ViewModel Tests

ViewModel tests verify the state transitions produced by user actions and Use Case results.

**Important scenarios include:**
* Valid search queries produce the expected loading and success states.
* Queries shorter than the minimum length do not trigger a search.
* Empty search results produce the `Empty` state.
* Network failures produce the appropriate error/offline state.
* Rate-limit failures produce the `RateLimited` state with reset information.
* Retry re-executes only the failed operation.
* Pagination loads additional results correctly.
* Duplicate results are not added.
* Bookmark actions produce the expected state changes.

### Use Case Tests

Use Case tests verify application rules independently of Android UI and framework details.

**Important scenarios include:**
* Search query validation.
* Repository search behavior.
* Commit history retrieval.
* Bookmark creation and removal.
* Bookmark uniqueness.
* Propagation of relevant application errors.
* Pagination behavior where business logic is owned by the Use Case.

### Room DAO Tests

Room DAO tests use a real test database rather than mocking Room behavior.

**Important scenarios include:**
* Inserting a bookmark.
* Retrieving saved bookmarks.
* Preventing duplicate bookmarks.
* Removing a bookmark.
* Persisting bookmarks after reopening the database.
* Emitting updated bookmark data through `Flow`.

### Repository and Data-Layer Tests

Tests at the repository/data boundary verify:
* DTO-to-domain mapping.
* Data-source selection.
* Network failure mapping.
* HTTP error mapping.
* Rate-limit detection and reset information handling.
* Local storage error mapping.

Framework-specific behavior is tested only where it affects the application's own behavior.

### State Restoration and Process Death Tests

These tests verify that the intended behavior is preserved after recreation, covering both configuration changes and process death, as defined in the Presentation Layer's State Restoration and Process Death section.

**Important scenarios include:**
* **Process recreation during a search** — the search query is restored, and results can be fetched again from the GitHub API.
* **Process recreation on repository details** — the screen recovers the repository identity and reloads the commit history.
* **App process killed and relaunched** — bookmarks remain available from Room, including after a full restart.
* **Device rotation** — relevant UI state is retained across the configuration change.

Process recreation and configuration changes are treated as distinct cases:
* A regular ViewModel survives configuration changes, so its in-memory state is preserved without restoration.
* In-memory state alone does not survive process death, so anything that must be retained across recreation is written to SavedStateHandle (ViewModel-owned state) or rememberSaveable (Compose-owned UI state), and verified separately from the configuration-change path.

### Test Doubles

Dependencies are replaced with controlled test doubles when testing a component in isolation.

| Component under test | Typical dependency |
| :--- | :--- |
| ViewModel | Fake or mock Use Case |
| Use Case | Fake or mock Repository |
| Repository | Fake data source or mocked API |
| DAO | Real in-memory Room database |
| Mapper | Real models |

Constructor injection allows these dependencies to be supplied directly without requiring the production DI graph.

### Coverage

The project targets >=70% coverage for ViewModels, Use Cases, and DAO-related test code.

Coverage is treated as a diagnostic metric rather than a definition of test quality. Critical behavior and failure paths take priority over achieving a percentage through low-value tests.

---

## 10. CI

Tests run automatically on every push and pull request.

The CI pipeline should:
1. Build the project.
2. Execute automated tests.
3. Report test failures.
4. Generate coverage information where configured.

A pull request is not considered ready when the required automated tests are failing.

---

## 11. Definition of Done for Testing

A feature is considered adequately tested when:
* Its important success and failure paths have automated tests.
* Relevant ViewModel, Use Case, Repository, or DAO behavior is covered.
* Tests pass locally.
* CI passes.
* Critical regression scenarios have been considered.
* No known failure path is left unhandled by the application.

