package com.andrl4b.githubrepoexplorer.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "bookmarks")
data class RepoEntity(
    @PrimaryKey val id: Long,
    val owner: String,
    @ColumnInfo(name = "repo_name") val repoName: String,
    @ColumnInfo(name = "avatar_url") val avatarUrl: String,
    val stars: Int,
    val about: String?,
    @ColumnInfo(name = "bookmarked_at") val bookmarkedAt: Long = System.currentTimeMillis()
)
