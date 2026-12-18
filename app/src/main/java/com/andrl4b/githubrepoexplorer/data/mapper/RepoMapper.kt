package com.andrl4b.githubrepoexplorer.data.mapper

import com.andrl4b.githubrepoexplorer.data.local.RepoEntity
import com.andrl4b.githubrepoexplorer.domain.model.Repo

fun RepoEntity.toRepo() = Repo(
    id = this.id,
    owner =this.owner,
    repoName = this.repoName,
    avatarUrl = this.avatarUrl,
    stars = this.stars,
    isBookmarked = true
)