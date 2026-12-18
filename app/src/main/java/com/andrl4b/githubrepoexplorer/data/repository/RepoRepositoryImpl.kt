package com.andrl4b.githubrepoexplorer.data.repository

import com.andrl4b.githubrepoexplorer.domain.error.AppResult
import com.andrl4b.githubrepoexplorer.domain.error.DataError
import com.andrl4b.githubrepoexplorer.domain.model.Commit
import com.andrl4b.githubrepoexplorer.domain.model.Repo
import com.andrl4b.githubrepoexplorer.domain.model.RepoDetail
import com.andrl4b.githubrepoexplorer.domain.repository.RepoRepository
import kotlinx.coroutines.flow.Flow

class RepoRepositoryImpl(): RepoRepository {
    override fun searchRepositories(keyWord: String): Flow<AppResult<Repo, DataError>> {
        TODO()
    }

    override suspend fun getRepositoryDetail(id: Long): AppResult<Repo, DataError> {
        TODO()
    }

    override suspend fun getCommitHistory(): AppResult<Commit, DataError> {
        TODO()
    }

    override suspend fun addBookmark(repoDetail: RepoDetail): AppResult<RepoDetail, DataError.Local> {
        TODO()
    }

    override suspend fun removeBookmark(id: Long): AppResult<Long, DataError.Local> {
        TODO()
    }

    override fun getBookmark(id: Long): Flow<AppResult<RepoDetail, DataError.Local>> {
        TODO()
    }
}