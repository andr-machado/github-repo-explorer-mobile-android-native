package com.andrl4b.githubrepoexplorer.data.mapper

import com.andrl4b.githubrepoexplorer.data.remote.dto.GithubCommitDto
import com.andrl4b.githubrepoexplorer.domain.model.Commit
import kotlin.String

fun GithubCommitDto.toCommit() = Commit(
    sha = TODO(),
    message = TODO(),
    authorName = TODO(),
    authorAvatarUrl = TODO(),
    date = TODO()
)