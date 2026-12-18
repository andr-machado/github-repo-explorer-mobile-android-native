package com.andrl4b.githubrepoexplorer.domain.usecase

import com.andrl4b.githubrepoexplorer.domain.error.AppResult
import com.andrl4b.githubrepoexplorer.domain.error.DataError
import com.andrl4b.githubrepoexplorer.domain.model.Repo
import kotlinx.coroutines.flow.Flow

class SearchReposUseCase {
    suspend operator fun invoke(): Flow<AppResult<Repo, DataError>> = TODO()
}