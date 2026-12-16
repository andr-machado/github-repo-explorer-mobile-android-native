package com.andrl4b.githubrepoexplorer.domain.repository

import com.andrl4b.githubrepoexplorer.domain.error.AppResult
import com.andrl4b.githubrepoexplorer.domain.error.DataError
import com.andrl4b.githubrepoexplorer.domain.model.Commit
import com.andrl4b.githubrepoexplorer.domain.model.Repo
import com.andrl4b.githubrepoexplorer.domain.model.RepoDetail
import kotlinx.coroutines.flow.Flow

interface RepoRepository {
    fun searchRepositories(keyWord: String): Flow<AppResult<Repo, DataError>>

    suspend fun getRepositoryDetail(id: Long): AppResult<Repo, DataError>

    suspend fun getCommitHistory(): AppResult<Commit, DataError>

    suspend fun addBookmark(repoDetail: RepoDetail): AppResult<Commit, DataError.Local>

    suspend fun removeBookmark(id: Long): AppResult<Commit, DataError.Local>

    suspend fun getBookmark(id: Long): Flow<AppResult<Commit, DataError.Local>>
}