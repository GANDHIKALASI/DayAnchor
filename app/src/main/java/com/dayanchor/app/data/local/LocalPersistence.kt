package com.dayanchor.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dayanchor.app.data.remote.FocusGroupConfig
import com.dayanchor.app.domain.insights.AppCategory
import com.dayanchor.app.domain.media.StudyAppearancePrefs
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSchedule
import com.dayanchor.app.domain.policy.FocusSession
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.OnboardingProfile
import com.dayanchor.app.domain.policy.PomodoroConfig
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleScope
import com.dayanchor.app.domain.policy.RuleSnapshot
import com.dayanchor.app.domain.policy.WebsitePolicyConfig
import com.dayanchor.app.domain.policy.YouTubeStudyConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dayAnchorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dayanchor_prefs",
)

@Entity(tableName = "block_events")
data class BlockEventEntity(
    @PrimaryKey val id: String,
    val timestampEpochMs: Long,
    val packageName: String,
    val ruleKind: String,
    val outcome: String,
    val reasonCode: String,
)

@Entity(tableName = "focus_history")
data class FocusHistoryEntity(
    @PrimaryKey val id: String,
    val completedAtEpochMs: Long,
    val localDateKey: String,
    val subjectTag: String,
    val mode: String,
    val durationSec: Int,
    val completedNormally: Boolean,
)

@Entity(tableName = "study_stamps")
data class StudyStampEntity(
    @PrimaryKey val id: String,
    val createdAtEpochMs: Long,
    val localDateKey: String,
    val subjectTag: String,
    val stampCode: String,
    val note: String,
)

@Dao
interface BlockEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: BlockEventEntity)

    @Query("SELECT * FROM block_events ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<BlockEventEntity>>

    @Query("SELECT COUNT(*) FROM block_events")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM block_events")
    suspend fun clearAll()
}

@Dao
interface FocusHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FocusHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<FocusHistoryEntity>)

    @Query("SELECT * FROM focus_history ORDER BY completedAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<FocusHistoryEntity>>

    @Query("SELECT * FROM focus_history ORDER BY completedAtEpochMs DESC")
    fun observeAll(): Flow<List<FocusHistoryEntity>>

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM focus_history WHERE localDateKey = :dateKey")
    fun observeTotalSecondsForDate(dateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM focus_history WHERE localDateKey = :dateKey")
    suspend fun getTotalSecondsForDate(dateKey: String): Int

    @Query("DELETE FROM focus_history")
    suspend fun clearAll()
}

@Dao
interface StudyStampDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stamp: StudyStampEntity)

    @Query("SELECT * FROM study_stamps ORDER BY createdAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<StudyStampEntity>>

    @Query("DELETE FROM study_stamps WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [BlockEventEntity::class, FocusHistoryEntity::class, StudyStampEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class DayAnchorDatabase : RoomDatabase() {
    abstract fun blockEventDao(): BlockEventDao
    abstract fun focusHistoryDao(): FocusHistoryDao
    abstract fun studyStampDao(): StudyStampDao

    companion object {
        @Volatile
        private var instance: DayAnchorDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_history` (
                        `id` TEXT NOT NULL,
                        `completedAtEpochMs` INTEGER NOT NULL,
                        `localDateKey` TEXT NOT NULL,
                        `subjectTag` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `durationSec` INTEGER NOT NULL,
                        `completedNormally` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_stamps` (
                        `id` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `localDateKey` TEXT NOT NULL,
                        `subjectTag` TEXT NOT NULL,
                        `stampCode` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): DayAnchorDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayAnchorDatabase::class.java,
                    "dayanchor.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}

/**
 * Transactional DataStore-backed store for active session state, rule snapshots,
 * Pomodoro preferences, subjects, and daily study goal.
 */
class LocalStateStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private val keyRuleSnapshot = stringPreferencesKey("rule_snapshot_json")
    private val keyFocusSession = stringPreferencesKey("focus_session_json")
    private val keyPomodoroConfig = stringPreferencesKey("pomodoro_config_json")
    private val keySubjects = stringPreferencesKey("subjects_json")
    private val keyDailyGoalMinutes = intPreferencesKey("daily_goal_minutes")
    private val keyAppearancePrefs = stringPreferencesKey("appearance_prefs_json")
    private val keyYouTubeStudyConfig = stringPreferencesKey("youtube_study_config_json")
    private val keyWebsitePolicyConfig = stringPreferencesKey("website_policy_config_json")
    private val keySchedules = stringPreferencesKey("focus_schedules_json")
    private val keyCategoryOverrides = stringPreferencesKey("app_category_overrides_json")
    private val keyFocusGroupConfig = stringPreferencesKey("focus_group_config_json")
    private val keyOnboardingProfile = stringPreferencesKey("onboarding_profile_json")
    private val keyNudgesEnabled = booleanPreferencesKey("nudges_enabled")

    val ruleSnapshot: Flow<RuleSnapshot> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyRuleSnapshot]
        if (raw != null) {
            val decoded = runCatching { json.decodeFromString<RuleSnapshot>(raw) }
                .getOrElse { defaultRuleSnapshot() }
            val existingIds = decoded.rules.map { it.id }.toSet()
            val missingDefaults = defaultRuleSnapshot().rules.filter { it.id !in existingIds }
            if (missingDefaults.isEmpty()) decoded else decoded.copy(rules = decoded.rules + missingDefaults)
        } else {
            defaultRuleSnapshot()
        }
    }

    val focusSession: Flow<FocusSession> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyFocusSession]
        if (raw != null) {
            runCatching { json.decodeFromString<FocusSession>(raw) }.getOrElse { defaultFocusSession() }
        } else {
            defaultFocusSession()
        }
    }

    val pomodoroConfig: Flow<PomodoroConfig> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyPomodoroConfig]
        if (raw != null) {
            runCatching { json.decodeFromString<PomodoroConfig>(raw) }.getOrElse { PomodoroConfig() }
        } else {
            PomodoroConfig()
        }
    }

    val subjects: Flow<List<String>> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keySubjects]
        if (raw != null) {
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrElse { DEFAULT_SUBJECTS }
        } else {
            DEFAULT_SUBJECTS
        }
    }

    val dailyGoalMinutes: Flow<Int> = context.dayAnchorDataStore.data.map { prefs ->
        prefs[keyDailyGoalMinutes] ?: 120
    }

    val appearancePrefs: Flow<StudyAppearancePrefs> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyAppearancePrefs]
        if (raw != null) {
            runCatching { json.decodeFromString<StudyAppearancePrefs>(raw) }.getOrElse { StudyAppearancePrefs() }
        } else {
            StudyAppearancePrefs()
        }
    }

    val youtubeStudyConfig: Flow<YouTubeStudyConfig> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyYouTubeStudyConfig]
        if (raw != null) {
            runCatching { json.decodeFromString<YouTubeStudyConfig>(raw) }.getOrElse { YouTubeStudyConfig() }
        } else {
            YouTubeStudyConfig()
        }
    }

    val websitePolicyConfig: Flow<WebsitePolicyConfig> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyWebsitePolicyConfig]
        if (raw != null) {
            runCatching { json.decodeFromString<WebsitePolicyConfig>(raw) }.getOrElse { WebsitePolicyConfig() }
        } else {
            WebsitePolicyConfig()
        }
    }

    val schedules: Flow<List<FocusSchedule>> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keySchedules]
        if (raw != null) {
            runCatching { json.decodeFromString<List<FocusSchedule>>(raw) }.getOrElse { emptyList() }
        } else {
            emptyList()
        }
    }

    val appCategoryOverrides: Flow<Map<String, AppCategory>> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyCategoryOverrides]
        if (raw != null) {
            runCatching { json.decodeFromString<Map<String, AppCategory>>(raw) }.getOrElse { emptyMap() }
        } else {
            emptyMap()
        }
    }

    val focusGroupConfig: Flow<FocusGroupConfig> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyFocusGroupConfig]
        if (raw != null) {
            runCatching { json.decodeFromString<FocusGroupConfig>(raw) }.getOrElse { FocusGroupConfig() }
        } else {
            FocusGroupConfig()
        }
    }

    val onboardingProfile: Flow<OnboardingProfile> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyOnboardingProfile]
        if (raw != null) {
            runCatching { json.decodeFromString<OnboardingProfile>(raw) }.getOrElse { OnboardingProfile() }
        } else {
            OnboardingProfile()
        }
    }

    val nudgesEnabled: Flow<Boolean> = context.dayAnchorDataStore.data.map { prefs ->
        prefs[keyNudgesEnabled] ?: true
    }

    suspend fun saveRuleSnapshot(snapshot: RuleSnapshot) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyRuleSnapshot] = json.encodeToString(snapshot)
        }
    }

    suspend fun saveFocusSession(session: FocusSession) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyFocusSession] = json.encodeToString(session)
        }
    }

    suspend fun savePomodoroConfig(config: PomodoroConfig) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyPomodoroConfig] = json.encodeToString(config)
        }
    }

    suspend fun saveSubjects(subjects: List<String>) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keySubjects] = json.encodeToString(subjects)
        }
    }

    suspend fun saveDailyGoalMinutes(minutes: Int) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyDailyGoalMinutes] = minutes.coerceIn(15, 720)
        }
    }

    suspend fun saveAppearancePrefs(prefsModel: StudyAppearancePrefs) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyAppearancePrefs] = json.encodeToString(prefsModel)
        }
    }

    suspend fun saveYouTubeStudyConfig(config: YouTubeStudyConfig) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyYouTubeStudyConfig] = json.encodeToString(config)
        }
    }

    suspend fun saveWebsitePolicyConfig(config: WebsitePolicyConfig) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyWebsitePolicyConfig] = json.encodeToString(config)
        }
    }

    suspend fun saveSchedules(schedules: List<FocusSchedule>) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keySchedules] = json.encodeToString(schedules)
        }
    }

    suspend fun saveAppCategoryOverrides(overrides: Map<String, AppCategory>) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyCategoryOverrides] = json.encodeToString(overrides)
        }
    }

    suspend fun saveFocusGroupConfig(config: FocusGroupConfig) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyFocusGroupConfig] = json.encodeToString(config)
        }
    }

    suspend fun saveOnboardingProfile(profile: OnboardingProfile) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyOnboardingProfile] = json.encodeToString(profile)
        }
    }

    suspend fun saveNudgesEnabled(enabled: Boolean) {
        context.dayAnchorDataStore.edit { prefs ->
            prefs[keyNudgesEnabled] = enabled
        }
    }

    companion object {
        val DEFAULT_SUBJECTS = listOf("General Study", "Math", "Reading", "Coding")

        fun defaultRuleSnapshot(): RuleSnapshot = RuleSnapshot(
            revision = 1L,
            updatedAtEpochMs = 0L,
            rules = listOf(
                Rule(
                    id = "default_ig_reels",
                    packageName = "com.instagram.android",
                    appLabel = "Instagram",
                    kind = RuleKind.SELECTIVE_VIEWER,
                    scope = RuleScope.ALWAYS_ON,
                    enabled = false,
                ),
                Rule(
                    id = "default_yt_shorts",
                    packageName = "com.google.android.youtube",
                    appLabel = "YouTube",
                    kind = RuleKind.SELECTIVE_VIEWER,
                    scope = RuleScope.ALWAYS_ON,
                    enabled = false,
                ),
                Rule(
                    id = "default_fb_reels",
                    packageName = "com.facebook.katana",
                    appLabel = "Facebook (Experimental)",
                    kind = RuleKind.SELECTIVE_VIEWER,
                    scope = RuleScope.ALWAYS_ON,
                    enabled = false,
                ),
                Rule(
                    id = "default_snap_spotlight",
                    packageName = "com.snapchat.android",
                    appLabel = "Snapchat (Experimental)",
                    kind = RuleKind.SELECTIVE_VIEWER,
                    scope = RuleScope.ALWAYS_ON,
                    enabled = false,
                ),
            ),
        )

        fun defaultFocusSession(): FocusSession = FocusSession(
            id = "idle",
            mode = FocusMode.COUNTDOWN,
            state = FocusSessionState.IDLE,
            subjectTag = "General Study",
            plannedDurationSec = 25 * 60,
            elapsedSec = 0,
        )
    }
}
