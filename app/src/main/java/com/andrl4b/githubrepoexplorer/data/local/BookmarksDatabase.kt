package com.andrl4b.githubrepoexplorer.data.local

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [RepoEntity::class],
    version = 1,
    exportSchema = true
)
abstract class BookmarksDatabase: RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
}
