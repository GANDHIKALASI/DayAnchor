package com.dayanchor.app.domain.backup

import com.dayanchor.app.domain.insights.AppCategory
import com.dayanchor.app.domain.media.StudyAppearancePrefs
import com.dayanchor.app.domain.policy.FocusSchedule
import com.dayanchor.app.domain.policy.PomodoroConfig
import com.dayanchor.app.domain.policy.RuleSnapshot
import com.dayanchor.app.domain.policy.WebsitePolicyConfig
import com.dayanchor.app.domain.policy.YouTubeStudyConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupHistoryItem(
    val id: String,
    val completedAtEpochMs: Long,
    val localDateKey: String,
    val subjectTag: String,
    val mode: String,
    val durationSec: Int,
    val completedNormally: Boolean,
)

@Serializable
data class DayAnchorBackup(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long,
    val ruleSnapshot: RuleSnapshot,
    val schedules: List<FocusSchedule> = emptyList(),
    val pomodoroConfig: PomodoroConfig = PomodoroConfig(),
    val subjects: List<String> = emptyList(),
    val dailyGoalMinutes: Int = 120,
    val appearancePrefs: StudyAppearancePrefs = StudyAppearancePrefs(),
    val youtubeStudyConfig: YouTubeStudyConfig = YouTubeStudyConfig(),
    val websitePolicyConfig: WebsitePolicyConfig = WebsitePolicyConfig(),
    val appCategoryOverrides: Map<String, AppCategory> = emptyMap(),
    val focusHistory: List<BackupHistoryItem> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encode(backup: DayAnchorBackup): String = json.encodeToString(backup)

    fun decode(rawJson: String): Result<DayAnchorBackup> = runCatching {
        val decoded = json.decodeFromString<DayAnchorBackup>(rawJson)
        require(decoded.schemaVersion in 1..DayAnchorBackup.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${decoded.schemaVersion}"
        }
        decoded
    }
}

