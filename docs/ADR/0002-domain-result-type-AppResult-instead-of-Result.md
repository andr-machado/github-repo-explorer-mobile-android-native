# ADR-0002: Name the domain result type `AppResult` instead of `Result`

- **Date:** 15-12-2026

## Context

The TDD §4 defines the domain result type as:

```kotlin
sealed interface Result<out D, out E : RootError> {
    data class Success<out D, out E : RootError>(val data: D) : Result<D, E>
    data class Error<out D, out E : RootError>(val error: E) : Result<D, E>
}
```

The simple name `Result` collides with `kotlin.Result` from the Kotlin
standard library. This is a real shadowing hazard, not a theoretical one:

- `kotlin.Result` is returned by `runCatching`, `Result.success(...)`,
  `Result.failure(...)`, and several coroutine / stdlib APIs.
- In any file that imports both, the unqualified `Result` resolves to the
  domain type and silently breaks stdlib usage, or the IDE auto-import
  picks the wrong one.
- `Result.success(...)` and `Result.failure(...)` read as if they were
  domain factories but are stdlib calls — a confusing, easy-to-miss bug.
- When a `kotlin.Result` needs to be passed around alongside the domain
  result (e.g., in a mapper that wraps a throwing call), both types must
  be fully qualified, which hurts readability.

The domain layer also cannot simply use `kotlin.Result` directly, because
`kotlin.Result<T>` only models failure as `Throwable`. The TDD's error
model is a typed `DataError` hierarchy (`Network`, `Remote`, `Local`),
not exceptions (see §4 Rules 1 and 2). So a custom result type is
required regardless; the only question is its name.

## Decision

Rename the domain result type from `Result` to `AppResult`.

```kotlin
sealed interface AppResult<out D, out E : RootError> {
    data class Success<out D, out E : RootError>(val data: D) : AppResult<D, E>
    data class Error<out D, out E : RootError>(val error: E) : AppResult<D, E>
}
```

The nested `Success` / `Error` variants keep their names. Only the
top-level sealed interface is renamed. The type stays in `domain/error/`
(per ADR-0001).

## Alternatives considered

- **Keep `Result` and accept the shadowing.** Rejected. The TDD already
  requires mappers to convert raw exceptions into `DataError` at the data
  boundary, and the natural tool for catching those exceptions is
  `runCatching` — which returns `kotlin.Result`. That means the most
  error-prone files in the codebase (mappers, data sources) are exactly
  the ones that need both types in scope. The shadowing risk concentrates
  where mistakes are most costly.

- **Keep `Result` and enforce `kotlin.Result` via fully-qualified names.**
  Rejected. Works, but relies on every contributor remembering the
  convention, and produces noisy call sites like
  `kotlin.Result.failure(ex)` next to domain `Result.Error(err)`. The
  asymmetry invites confusion.


## Consequences

- **TDD updates required:**
    - §4 "Error Model" — replace the `Result` declaration and prose
      ("`Result` has two outcomes", "`Result.Error`") with `AppResult`.
    - §4 error-mapping diagrams — `Result.Error` → `AppResult.Error`.
    - §6 Error Flow diagram — "Result / Typed Error" → "AppResult / Typed
      Error".
    - §7 "Conceptual Flow" diagram — same change.
- **Code:** every use-case signature, the `RepoRepository` interface,
  and any mapper returning the domain result switches from `Result<D, E>`
  to `AppResult<D, E>`. `Success` / `Error` constructors are unchanged.
- **Benefits:** `kotlin.Result` remains available unqualified throughout
  the codebase, so `runCatching`, `Result.success`, and `Result.failure`
  work without fully-qualified names. IDE auto-import becomes
  unambiguous.
- **Cost:** one-time rename. The TDD is the only consumer today, so the
  cost is editing prose and one code block — no migration of existing
  code.
- **Naming discipline going forward:** any type that extends
  `RootError` or represents a domain outcome should avoid simple names
  that exist in `kotlin.*` or `kotlinx.*` (e.g., prefer `AppError` over
  `Error` if a top-level error type is ever introduced).
- **Review checklist:** when adding a new sealed result-like type, check
  that its simple name does not collide with `kotlin.Result`,
  `kotlin.Pair`, `kotlin.Triple`, or other commonly auto-imported
  stdlib types.