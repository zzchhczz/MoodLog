package com.moodlog.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [MoodLevelEntity::class, EntryEntity::class, ActivityEntity::class, EntryActivityEntity::class, ReminderEntity::class, NoteTemplateEntity::class,
        GoalEntity::class, ImportantDayEntity::class, DayMetricEntity::class, QuickNoteEntity::class],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class MoodLogDatabase : RoomDatabase() {
    abstract fun moodLevelDao(): MoodLevelDao
    abstract fun entryDao(): EntryDao
    abstract fun activityDao(): ActivityDao
    abstract fun entryActivityDao(): EntryActivityDao
    abstract fun reminderDao(): ReminderDao
    abstract fun noteTemplateDao(): NoteTemplateDao
    abstract fun goalDao(): GoalDao
    abstract fun importantDayDao(): ImportantDayDao
    abstract fun dayMetricDao(): DayMetricDao
    abstract fun quickNoteDao(): QuickNoteDao
}

private const val COMMON = "`uuid` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `deviceId` TEXT NOT NULL"

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE mood_levels ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE mood_levels ADD COLUMN emoji TEXT")
        db.execSQL("UPDATE mood_levels SET position = 5 - level")
        db.execSQL("ALTER TABLE activities ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE IF NOT EXISTS `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `daysMask` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, $COMMON)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reminders_uuid` ON `reminders` (`uuid`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `note_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `position` INTEGER NOT NULL, $COMMON)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_note_templates_uuid` ON `note_templates` (`uuid`)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `templateKey` TEXT NOT NULL, `title` TEXT NOT NULL, `targetDays` INTEGER NOT NULL, `startDay` INTEGER NOT NULL, `checkedDays` TEXT NOT NULL, `archived` INTEGER NOT NULL, $COMMON)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_goals_uuid` ON `goals` (`uuid`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `important_days` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `yearly` INTEGER NOT NULL, `remindDaysBefore` INTEGER NOT NULL, $COMMON)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_important_days_uuid` ON `important_days` (`uuid`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `day_metrics` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `epochDay` INTEGER NOT NULL, `kind` TEXT NOT NULL, `value` REAL NOT NULL, `text` TEXT, $COMMON)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_day_metrics_uuid` ON `day_metrics` (`uuid`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_day_metrics_epochDay_kind` ON `day_metrics` (`epochDay`, `kind`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `quick_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, $COMMON)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_quick_notes_uuid` ON `quick_notes` (`uuid`)")
    }
}
