# ADR-0001: Dedicated `domain/error/` package

- **Date:** 15-12-2026

## Context
The TDD §4 defines a typed error model (`Result`, `RootError`, `DataError`
with nested `Network`/`Remote`/`Local`), but §3's package structure has no
home for it. These types are referenced by Use Cases, the Repository
interface, mappers, and ViewModels.

## Decision
Place the error model in `domain/error/`, separate from `domain/model/`.

## Alternatives considered
- `domain/model/` — rejected: conflates business data (Repo, Commit,
  RepoDetail) with cross-cutting error contracts.
- `core/error/` — rejected: no `core/` module exists; premature for a
  single-module app.

## Consequences
- §3 package structure updated.
- §4 Rule 9 enforced by a lint check: no `data.*`, `androidx.*`,
  `retrofit2.*`, or `room.*` imports under `domain/error/`.
- §4 Rule 10 audit ("every new error type has a UI mapping") becomes a
  single-folder scan.