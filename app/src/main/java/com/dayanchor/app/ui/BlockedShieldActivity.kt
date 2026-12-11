package com.dayanchor.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dayanchor.app.DayAnchorApp
import com.dayanchor.app.MainActivity
import com.dayanchor.app.domain.media.StudyAppearancePrefs
import com.dayanchor.app.ui.theme.DayAnchorTheme
import java.util.Locale

class BlockedShieldActivity : ComponentActivity() {

    private var appLabelState by mutableStateOf("App")
    private var reasonCodeState by mutableStateOf("WHOLE_APP_RULE_ACTIVE")
    private var remainingSecState by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readExtras(intent)

        setContent {
            val appearancePrefs by (application as DayAnchorApp)
                .stateStore
                .appearancePrefs
                .collectAsState(initial = StudyAppearancePrefs())
            DayAnchorTheme(themeId = appearancePrefs.themeId) {
                Scaffold { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = "DayAnchor protection shield",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(14.dp)
                                            .size(40.dp),
                                    )
                                }
                                Text(
                                    text = "$appLabelState is paused",
                                    style = MaterialTheme.typography.headlineMedium,
                                    textAlign = TextAlign.Center,
                                )
                                val reasonText = when (reasonCodeState) {
                                    "DAILY_LIMIT_EXHAUSTED" ->
                                        "You reached your daily limit for $appLabelState."
                                    "ADULT_SITE_BLOCKED" ->
                                        "$appLabelState is blocked by DayAnchor adult-site filtering."
                                    "WEBSITE_BLOCKED" ->
                                        "$appLabelState is on your blocked websites list."
                                    "STUDY_ALLOWLIST_ONLY" ->
                                        "$appLabelState is not in your Browser Study Mode allowlist."
                                    "YOUTUBE_STUDY_CHANNEL_BLOCKED" ->
                                        "This channel is not in your YouTube Study Mode allowlist."
                                    else ->
                                        "Whole-app blocking is active for $appLabelState."
                                }
                                Text(
                                    text = reasonText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                remainingSecState?.let { sec ->
                                    val mins = sec / 60
                                    val rem = sec % 60
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "Focus remaining · %02d:%02d",
                                                mins,
                                                rem,
                                            ),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    startActivity(
                                        Intent(this@BlockedShieldActivity, MainActivity::class.java).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                        },
                                    )
                                    finish()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Return to DayAnchor")
                            }
                            OutlinedButton(
                                onClick = {
                                    val home = Intent(Intent.ACTION_MAIN).apply {
                                        addCategory(Intent.CATEGORY_HOME)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    startActivity(home)
                                    finish()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Go to Home screen")
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
    }

    private fun readExtras(intent: Intent?) {
        appLabelState = intent?.getStringExtra(EXTRA_APP_LABEL) ?: "App"
        reasonCodeState = intent?.getStringExtra(EXTRA_REASON_CODE) ?: "WHOLE_APP_RULE_ACTIVE"
        remainingSecState = if (intent?.hasExtra(EXTRA_REMAINING_SECONDS) == true) {
            intent.getIntExtra(EXTRA_REMAINING_SECONDS, 0)
        } else {
            null
        }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_LABEL = "extra_app_label"
        const val EXTRA_REASON_CODE = "extra_reason_code"
        const val EXTRA_REMAINING_SECONDS = "extra_remaining_seconds"
    }
}

