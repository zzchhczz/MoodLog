package com.moodlog.app.di

import android.content.Context
import androidx.room.Room
import com.moodlog.app.data.db.MoodLogDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun db(@ApplicationContext c: Context): MoodLogDatabase =
        Room.databaseBuilder(c, MoodLogDatabase::class.java, "moodlog.db")
            .addMigrations(com.moodlog.app.data.db.MIGRATION_1_2, com.moodlog.app.data.db.MIGRATION_2_3).build()

    @Provides fun moodDao(db: MoodLogDatabase) = db.moodLevelDao()
    @Provides fun entryDao(db: MoodLogDatabase) = db.entryDao()
    @Provides fun activityDao(db: MoodLogDatabase) = db.activityDao()
    @Provides fun entryActivityDao(db: MoodLogDatabase) = db.entryActivityDao()
    @Provides fun reminderDao(db: MoodLogDatabase) = db.reminderDao()
    @Provides fun noteTemplateDao(db: MoodLogDatabase) = db.noteTemplateDao()
    @Provides fun goalDao(db: MoodLogDatabase) = db.goalDao()
    @Provides fun importantDayDao(db: MoodLogDatabase) = db.importantDayDao()
    @Provides fun dayMetricDao(db: MoodLogDatabase) = db.dayMetricDao()
    @Provides fun quickNoteDao(db: MoodLogDatabase) = db.quickNoteDao()
}
