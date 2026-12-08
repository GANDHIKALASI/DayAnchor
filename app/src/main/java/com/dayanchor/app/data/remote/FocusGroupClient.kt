package com.dayanchor.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class FocusGroupConfig(
    val serverUrl: String = "",
    val inviteCode: String = "",
    val displayName: String = "",
    val syncEnabled: Boolean = false,
)

@Serializable
data class RoomMemberEntry(
    val displayName: String,
    val focusedMinutesToday: Int,
    val streakDays: Int,
    val isFocusingNow: Boolean,
)

@Serializable
data class JoinRoomRequest(
    val inviteCode: String,
    val displayName: String,
    val focusedMinutesToday: Int,
    val streakDays: Int,
)

@Serializable
data class RoomLeaderboardResponse(
    val roomName: String,
    val members: List<RoomMemberEntry> = emptyList(),
)

/**
 * S01-S03: Opt-in self-hosted Focus Groups client.
 * Local solo features work completely offline when [FocusGroupConfig.syncEnabled] is false.
 */
class FocusGroupClient {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun syncAndFetchRoom(
        config: FocusGroupConfig,
        focusedMinutesToday: Int,
        streakDays: Int,
    ): Result<RoomLeaderboardResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val base = config.serverUrl.trim().trimEnd('/')
            require(base.startsWith("https://") || base.startsWith("http://")) {
                "Server URL must start with http:// or https://"
            }
            require(config.inviteCode.isNotBlank()) { "Invite code is required" }

            val url = URL("$base/api/v1/rooms/sync")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5_000
                readTimeout = 5_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            val payload = json.encodeToString(
                JoinRoomRequest(
                    inviteCode = config.inviteCode.trim(),
                    displayName = config.displayName.trim().ifEmpty { "Student" },
                    focusedMinutesToday = focusedMinutesToday,
                    streakDays = streakDays,
                ),
            )
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            conn.disconnect()

            check(code in 200..299) { "Server returned HTTP $code" }
            json.decodeFromString<RoomLeaderboardResponse>(body)
        }
    }
}

