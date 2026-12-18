package com.andrl4b.githubrepoexplorer.data.mapper

import com.andrl4b.githubrepoexplorer.data.remote.dto.GithubRepositoryDto
import com.andrl4b.githubrepoexplorer.domain.model.RepoDetail

fun GithubRepositoryDto.toRepoDetail() = RepoDetail(
    id = TODO(),
    owner = TODO(),
    repoName = TODO(),
    stars = TODO(),
    watchers = TODO(),
    forks = TODO(),
    avatarUrl = TODO(),
    about = TODO(),
    isBookmarked = TODO()
)