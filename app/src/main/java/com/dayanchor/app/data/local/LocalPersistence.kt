package com.dayanchor.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSession
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleScope
import com.dayanchor.app.domain.policy.RuleSnapshot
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

@Database(
    entities = [BlockEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DayAnchorDatabase : RoomDatabase() {
    abstract fun blockEventDao(): BlockEventDao

    companion object {
        @Volatile
        private var instance: DayAnchorDatabase? = null

        fun getInstance(context: Context): DayAnchorDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayAnchorDatabase::class.java,
                    "dayanchor.db",
                ).build().also { instance = it }
            }
    }
}

/**
 * Transactional DataStore-backed store for active session state and rule snapshots.
 */
class LocalStateStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private val keyRuleSnapshot = stringPreferencesKey("rule_snapshot_json")
    private val keyFocusSession = stringPreferencesKey("focus_session_json")

    val ruleSnapshot: Flow<RuleSnapshot> = context.dayAnchorDataStore.data.map { prefs ->
        val raw = prefs[keyRuleSnapshot]
        if (raw != null) {
            runCatching { json.decodeFromString<RuleSnapshot>(raw) }.getOrElse { defaultRuleSnapshot() }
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

    companion object {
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

