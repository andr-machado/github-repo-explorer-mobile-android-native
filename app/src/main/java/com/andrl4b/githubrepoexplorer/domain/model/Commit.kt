package com.andrl4b.githubrepoexplorer.domain.model

data class Commit(
    val sha: String,
    val message: String,
    val authorName: String,
    val authorAvatarUrl: String?,
    val date: String
)
