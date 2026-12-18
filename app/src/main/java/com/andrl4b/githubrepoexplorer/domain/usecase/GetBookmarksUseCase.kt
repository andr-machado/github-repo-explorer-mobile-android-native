package com.andrl4b.githubrepoexplorer.domain.usecase

import com.andrl4b.githubrepoexplorer.domain.error.AppResult
import com.andrl4b.githubrepoexplorer.domain.error.DataError
import com.andrl4b.githubrepoexplorer.domain.model.RepoDetail
import kotlinx.coroutines.flow.Flow

class GetBookmarksUseCase {
    suspend operator fun invoke(): Flow<AppResult<RepoDetail, DataError.Local>> = TODO()
}