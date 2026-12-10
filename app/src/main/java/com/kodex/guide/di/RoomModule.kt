package com.kodex.guide.di

import android.content.Context
import androidx.room.Room
import com.kodex.guide.BuildConfig
import com.kodex.guide.ui.db.SavedDao
import com.kodex.guide.ui.db.MainDb
import com.kodex.guide.ui.db.MyPostDao
import com.kodex.guide.ui.db.RoomDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RoomModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): MainDb {
        val isDebug = BuildConfig.DEBUG
        val dbName = if (isDebug) "books_dev" else "books"
        val builder = Room.databaseBuilder(
            context,
            MainDb::class.java,
            dbName
        )
        if (BuildConfig.DEBUG) {
            builder.fallbackToDestructiveMigration(dropAllTables = true)
        } else {
            builder.addMigrations(
                MainDb.MIGRATION_9_10,
                MainDb.MIGRATION_11_12
            )
        }

        return builder.build()
    }
    @Provides
    @Singleton
    fun provideDraftDao(database: MainDb): SavedDao {
        return database.savedDao()
    }

    @Provides
    @Singleton
    fun providePostDao(database: MainDb): RoomDao {
        return database.bookDao()
    }

    @Provides
    @Singleton
    fun provideMyPostDao(database: MainDb): MyPostDao {
        return database.myPostDao()
    }
}

