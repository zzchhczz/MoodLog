package com.moodlog.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodLevelDao {
    @Query("SELECT * FROM mood_levels WHERE deleted = 0 ORDER BY position ASC, level DESC") fun observeAll(): Flow<List<MoodLevelEntity>>
    @Query("SELECT * FROM mood_levels ORDER BY level DESC") suspend fun getAllIncludingDeleted(): List<MoodLevelEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<MoodLevelEntity>)
    @Update suspend fun updateAll(items: List<MoodLevelEntity>)
    @Update suspend fun update(item: MoodLevelEntity)
    @Insert suspend fun insert(item: MoodLevelEntity): Long
}

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries WHERE deleted = 0 ORDER BY epochDay DESC") fun observeAll(): Flow<List<EntryEntity>>
    @Query("SELECT * FROM entries WHERE epochDay = :epochDay LIMIT 1") suspend fun getByDay(epochDay: Long): EntryEntity?
    @Query("SELECT * FROM entries") suspend fun getAllIncludingDeleted(): List<EntryEntity>
    @Query("UPDATE entries SET moodId = :to, updatedAt = :now, deviceId = :dev WHERE moodId = :from") suspend fun moveMood(from: Long, to: Long, now: Long, dev: String)
    @Insert suspend fun insert(entry: EntryEntity): Long
    @Update suspend fun update(entry: EntryEntity)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities WHERE deleted = 0 ORDER BY favorite DESC, position ASC, id ASC") fun observeAll(): Flow<List<ActivityEntity>>
    @Query("SELECT * FROM activities WHERE deleted = 0 ORDER BY position ASC, id ASC") fun observeByPosition(): Flow<List<ActivityEntity>>
    @Update suspend fun updateAll(items: List<ActivityEntity>)
    @Query("SELECT * FROM activities") suspend fun getAllIncludingDeleted(): List<ActivityEntity>
    @Query("SELECT COALESCE(MAX(position), -1) FROM activities") suspend fun maxPosition(): Int
    @Insert suspend fun insert(item: ActivityEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<ActivityEntity>)
    @Update suspend fun update(item: ActivityEntity)
}

@Dao
interface EntryActivityDao {
    @Query("SELECT * FROM entry_activities WHERE entryId = :entryId") suspend fun getByEntryId(entryId: Long): List<EntryActivityEntity>
    @Query("SELECT activityId FROM entry_activities WHERE entryId = :entryId AND deleted = 0") suspend fun getActiveActivityIds(entryId: Long): List<Long>
    @Query("SELECT * FROM entry_activities WHERE deleted = 0") fun observeActive(): Flow<List<EntryActivityEntity>>
    @Query("SELECT * FROM entry_activities") suspend fun getAll(): List<EntryActivityEntity>
    @Insert suspend fun insert(item: EntryActivityEntity): Long
    @Update suspend fun update(item: EntryActivityEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE deleted = 0 ORDER BY hour, minute, id") fun observeAll(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM reminders") suspend fun getAllIncludingDeleted(): List<ReminderEntity>
    @Query("SELECT * FROM reminders WHERE id = :id") suspend fun getById(id: Long): ReminderEntity?
    @Insert suspend fun insert(item: ReminderEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnore(item: ReminderEntity): Long
    @Update suspend fun update(item: ReminderEntity)
}

@Dao
interface NoteTemplateDao {
    @Query("SELECT * FROM note_templates WHERE deleted = 0 ORDER BY position, id") fun observeAll(): Flow<List<NoteTemplateEntity>>
    @Query("SELECT * FROM note_templates") suspend fun getAllIncludingDeleted(): List<NoteTemplateEntity>
    @Query("SELECT COALESCE(MAX(position), -1) FROM note_templates") suspend fun maxPosition(): Int
    @Insert suspend fun insert(item: NoteTemplateEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<NoteTemplateEntity>)
    @Update suspend fun update(item: NoteTemplateEntity)
    @Update suspend fun updateAll(items: List<NoteTemplateEntity>)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE deleted = 0 ORDER BY archived, startDay DESC, id DESC") fun observeAll(): Flow<List<GoalEntity>>
    @Query("SELECT * FROM goals") suspend fun getAllIncludingDeleted(): List<GoalEntity>
    @Query("SELECT * FROM goals WHERE id = :id") suspend fun getById(id: Long): GoalEntity?
    @Insert suspend fun insert(item: GoalEntity): Long
    @Update suspend fun update(item: GoalEntity)
}

@Dao
interface ImportantDayDao {
    @Query("SELECT * FROM important_days WHERE deleted = 0 ORDER BY epochDay, id") fun observeAll(): Flow<List<ImportantDayEntity>>
    @Query("SELECT * FROM important_days") suspend fun getAllIncludingDeleted(): List<ImportantDayEntity>
    @Query("SELECT * FROM important_days WHERE deleted = 0") suspend fun getActive(): List<ImportantDayEntity>
    @Insert suspend fun insert(item: ImportantDayEntity): Long
    @Update suspend fun update(item: ImportantDayEntity)
}

@Dao
interface DayMetricDao {
    @Query("SELECT * FROM day_metrics WHERE deleted = 0") fun observeAll(): Flow<List<DayMetricEntity>>
    @Query("SELECT * FROM day_metrics") suspend fun getAllIncludingDeleted(): List<DayMetricEntity>
    @Query("SELECT * FROM day_metrics WHERE epochDay = :day AND kind = :kind LIMIT 1") suspend fun get(day: Long, kind: String): DayMetricEntity?
    @Insert suspend fun insert(item: DayMetricEntity): Long
    @Update suspend fun update(item: DayMetricEntity)
}

@Dao
interface QuickNoteDao {
    @Query("SELECT * FROM quick_notes WHERE deleted = 0 ORDER BY createdAt DESC") fun observeAll(): Flow<List<QuickNoteEntity>>
    @Query("SELECT * FROM quick_notes") suspend fun getAllIncludingDeleted(): List<QuickNoteEntity>
    @Query("SELECT * FROM quick_notes WHERE id = :id") suspend fun getById(id: Long): QuickNoteEntity?
    @Insert suspend fun insert(item: QuickNoteEntity): Long
    @Update suspend fun update(item: QuickNoteEntity)
}
