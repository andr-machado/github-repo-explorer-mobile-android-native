package com.andrl4b.githubrepoexplorer.data.remote

import com.andrl4b.githubrepoexplorer.data.remote.dto.GithubCommitDto
import com.andrl4b.githubrepoexplorer.data.remote.dto.GithubRepositoryDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface for the GitHub REST API (v3).
 *
 * All endpoints are subject to GitHub's primary rate limit. Callers should be aware
 * that the rate-limit state is delivered through **response headers**, not the body,
 * so it must be captured at the HTTP layer (see [Rate limits][rate-limits] below).
 *
 * ### Request headers
 *
 * Every request made through this interface **must** carry the following headers.
 * They are identical for all endpoints, so they are **injected globally by a shared
 * `OkHttp` interceptor** configured on the client used by this Retrofit instance —
 * they are intentionally *not* declared per method with `@Headers`/`@Header`.
 * The table below documents the contract that the interceptor enforces:
 *
 * | Header | Value | Purpose |
 * | --- | --- | --- |
 * | `Accept` | `application/vnd.github+json` | Expected response format |
 * | `X-GitHub-Api-Version` | `V3` | API version |
 * | `User-Agent` | `github-repo-explorer/1.0` | Required by GitHub API |
 *
 * > **Note:** This interface is not self-contained with respect to headers. It relies
 * > on the shared `OkHttp` client to attach `Accept`, `X-GitHub-Api-Version` and `User-Agent` to
 * > every outgoing request. Any new endpoint added here inherits that behavior
 * > automatically — do not re-declare these headers on individual methods.
 *
 * ### Rate-limit handling guidance
 * - Treat `X-RateLimit-Remaining == 0` as a signal to pause requests until
 *   `X-RateLimit-Reset`.
 * - When a `403` or `429` includes `Retry-After`, honor that delay before retrying.
 * - Unauthenticated requests are limited to a low ceiling; authenticated requests
 *   (token via `Authorization: Bearer <token>`) receive a higher one. Token injection
 *   is likewise handled by the shared `OkHttp` client.
 *
 * @see <a href="https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api">GitHub REST API rate limits</a>
 * @see <a href="https://docs.github.com/en/rest/using-the-rest-api/getting-started-with-the-rest-api">GitHub REST API getting started</a>
 */

interface GithubApi {

    @GET("/search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int
    ): List<GithubRepositoryDto>

    @GET("/repos/{owner}/{repo}/commits")
    suspend fun getRepositoryCommits(
        @Path("owner") owner: String,
        @Path("repo") repoName: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int
    ): List<GithubCommitDto>
}