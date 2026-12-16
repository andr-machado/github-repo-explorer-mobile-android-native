package com.andrl4b.githubrepoexplorer.domain.error

sealed interface DataError : RootError {

    sealed interface Network : DataError {
        data object RequestTimeout : Network
        data object NoInternet : Network
        data object Unknown : Network
    }

    sealed interface Remote : DataError {
        data class TooManyRequests(
            val resetTimeEpochSeconds: Long? = null
        ) : Remote
        data object ServerError : Remote
        data object NotFound : Remote
    }

    sealed interface Local : DataError {
        data object DiskFull : Local
        data object NotFound : Local
    }
}