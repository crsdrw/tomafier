package com.tomafier.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities =
        [
            ArticleEntity::class,
            ArticleItemCrossRef::class,
            MediaItemEntity::class,
            TitleMatchEntity::class,
        ],
    version = 1,
    exportSchema = true,
)
internal abstract class TomafierDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao

    abstract fun mediaDao(): MediaDao
}
