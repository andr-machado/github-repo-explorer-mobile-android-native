package com.andrl4b.githubrepoexplorer.domain.model

data class Repo(
    val id: Long,
    val owner: String,
    val repoName: String,
    val avatarUrl: String,
    val stars: Int,
    val isBookmarked: Boolean = false
)
