package com.andrl4b.githubrepoexplorer.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks ORDER BY bookmarked_At DESC")
    fun getBookmarks(): Flow<List<RepoEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE id = :repoId)")
    fun isBookmarked(repoId: Long): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: RepoEntity)

    @Query("DELETE FROM bookmarks WHERE id = :repoId")
    suspend fun deleteBookmark(repoId: Long)
}
