package com.andrl4b.githubrepoexplorer.domain.usecase

import com.andrl4b.githubrepoexplorer.domain.error.AppResult
import com.andrl4b.githubrepoexplorer.domain.error.DataError
import com.andrl4b.githubrepoexplorer.domain.model.Commit

class GetCommitHistoryUseCase {
    suspend operator fun invoke(): AppResult<Commit, DataError> = TODO()
}