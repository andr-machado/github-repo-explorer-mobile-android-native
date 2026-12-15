package com.andrl4b.githubrepoexplorer.domain.model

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
