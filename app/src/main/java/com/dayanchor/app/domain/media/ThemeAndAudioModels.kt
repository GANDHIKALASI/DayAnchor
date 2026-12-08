package com.dayanchor.app.domain.media

import kotlinx.serialization.Serializable

@Serializable
enum class StudyThemeId(
    val displayName: String,
    val description: String,
) {
    DAYLIGHT_PAPER("Daylight Paper", "Soft off-white & deep slate ink"),
    AURORA_FOREST("Aurora Forest", "Deep forest & calm aurora green"),
    MIDNIGHT_SLATE("Midnight Slate", "Low-glare dark study surface"),
    WARM_TERRACOTTA("Warm Terracotta", "Warm sand & amber-clay accents"),
}

@Serializable
enum class FocusSoundId(
    val displayName: String,
    val subtitle: String,
) {
    NONE("Silent", "No background sound"),
    RAIN("Soft Rain", "Filtered pink-noise rainfall"),
    LOFI_PULSE("Lo-fi Pulse", "Warm low-tempo harmonic chord"),
    DEEP_AMBIENCE("Deep Ambience", "Low-frequency drone for deep work"),
    WHITE_NOISE("White Noise", "Steady broadband masking"),
    SPACE_DRIFT("Space Drift", "Slow shimmering fifths"),
    BINAURAL_40HZ("Binaural 40Hz", "200Hz / 240Hz stereo focus beat"),
}

@Serializable
data class StudyAppearancePrefs(
    val themeId: StudyThemeId = StudyThemeId.DAYLIGHT_PAPER,
    val soundId: FocusSoundId = FocusSoundId.NONE,
    val soundVolume: Float = 0.6f,
    val soundMuted: Boolean = false,
)

