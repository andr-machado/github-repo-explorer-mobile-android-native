package com.andrl4b.githubrepoexplorer.domain.error

sealed interface AppResult<out D, out E : RootError> {
    data class Success<out D, out E : RootError>(
        val data: D
    ) : AppResult<D, E>
    data class Error<out D, out E : RootError>(
        val error: E
    ) : AppResult<D, E>
}