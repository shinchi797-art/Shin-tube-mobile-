package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        VideoEntity::class,
        CommentEntity::class,
        VideoLikeEntity::class,
        VideoViewEntity::class,
        SubscriptionEntity::class,
        WatchLaterEntity::class,
        PlaylistEntity::class,
        PostEntity::class,
        PostLikeEntity::class,
        ChannelStickerEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        NotificationEntity::class,
        LiveStreamEntity::class,
        YouTubeChannelBonusEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shinTubeDao(): ShinTubeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shintube_database.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
