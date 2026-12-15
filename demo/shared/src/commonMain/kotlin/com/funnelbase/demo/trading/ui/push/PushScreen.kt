package com.funnelbase.demo.trading.ui.push

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funnelbase.demo.trading.analytics.Screens
import com.funnelbase.demo.trading.analytics.TrackScreenView
import com.funnelbase.demo.trading.platform.PushSimulator
import com.funnelbase.demo.trading.platform.isAndroid
import com.funnelbase.demo.trading.platform.openNotificationSettings
import com.funnelbase.demo.trading.push.PushSimulation
import com.funnelbase.demo.trading.ui.common.Pill
import com.funnelbase.demo.trading.ui.common.SectionCard
import com.funnelbase.demo.trading.ui.common.SectionHeader
import com.funnelbase.demo.trading.ui.common.StatRow
import com.funnelbase.demo.trading.ui.theme.NumericTextStyle
import com.funnelbase.demo.trading.ui.theme.TradeDemoColors
import com.funnelbase.kmp.Analytics
import com.funnelbase.kmp.TokenKinds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.launch

/**
 * Push, from the device's side: whether notifications are allowed, which token this install
 * registered, and a way to see a campaign without waiting for one.
 *
 * It is a demo screen, so it shows the machinery rather than hiding it. The simulate buttons are
 * the part worth having: they show the same `data` map Funnelbase sends, so the notification, its
 * buttons and the tap can all be seen on an emulator or a simulator with no provider at all.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalUuidApi::class)
@Composable
fun PushScreen(onBack: () -> Unit, onTopics: () -> Unit) {
    TrackScreenView(Screens.PUSH)

    val scope = rememberCoroutineScope()
    // Asked of the system, which answers on its own time; "blocked" until it has.
    var allowed by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { allowed = Analytics.push.notificationsEnabled() }
    var token by remember { mutableStateOf(Analytics.push.registeredToken()) }
    var manualToken by remember { mutableStateOf("") }
    var simulated by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard {
                SectionHeader("Permission") {
                    Pill(
                        text = if (allowed) "Allowed" else "Blocked",
                        color = if (allowed) TradeDemoColors.Up else TradeDemoColors.Down,
                    )
                }
                Text(
                    if (isAndroid) {
                        "From Android 13 a push needs the person's permission. The app decides when to ask: " +
                            "the SDK shows the system's prompt when shared code calls requestPermission()."
                    } else {
                        "A push needs the person's permission. The app decides when to ask: the SDK shows " +
                            "the system's prompt when shared code calls requestPermission()."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TradeDemoColors.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (!allowed) {
                    Button(
                        onClick = {
                            scope.launch {
                                // The system shows its prompt once. After a refusal the only way
                                // back is its settings, so a second press goes there.
                                if (asked) {
                                    openNotificationSettings()
                                } else {
                                    asked = true
                                    allowed = Analytics.push.requestPermission()
                                    // Whatever the person chose, the registry needs to hear it:
                                    // the token's status is the permission.
                                    Analytics.push.refreshToken()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        Text("Allow notifications")
                    }
                }
            }

            SectionCard {
                SectionHeader("Topics")
                Text(
                    "Which kinds of message you want, one switch each. The list is the dashboard's, and a " +
                        "campaign sent under a topic skips whoever switched it off.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TradeDemoColors.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                OutlinedButton(
                    onClick = onTopics,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text("Choose topics")
                }
            }

            SectionCard {
                SectionHeader("This install's token")
                Text(
                    token ?: "None registered yet. With a push provider configured the app registers one at " +
                        "startup; without it, paste any string below and the dashboard can target this install " +
                        "through a custom gateway.",
                    style = if (token == null) MaterialTheme.typography.bodySmall else NumericTextStyle,
                    color = if (token == null) TradeDemoColors.TextSecondary else TradeDemoColors.TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
                OutlinedTextField(
                    value = manualToken,
                    onValueChange = { manualToken = it },
                    label = { Text("A token of your own") },
                    placeholder = { Text("opaque-…") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                OutlinedButton(
                    onClick = {
                        val value = manualToken.trim().ifBlank { "opaque-" + Uuid.random() }
                        Analytics.push.setToken(value, TokenKinds.OPAQUE)
                        manualToken = ""
                        token = Analytics.push.registeredToken()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Text("Register it")
                }
            }

            SectionCard {
                SectionHeader("See a campaign") {
                    if (simulated > 0) Pill(text = "$simulated sent", color = TradeDemoColors.Accent)
                }
                Text(
                    "The same payload the platform sends, shown here without a provider. The notification " +
                        "and the tap are real: tapping it reports the open and lands on the screen it names.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TradeDemoColors.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                SimulateButton("Basic notification", { PushSimulation.basic(delivery()) }) { simulated += 1 }
                SimulateButton("With an image and two buttons", { PushSimulation.rich(delivery()) }) { simulated += 1 }
                SimulateButton("Collapsing: replaces the last one", { PushSimulation.collapsing(delivery()) }) { simulated += 1 }
                StatRow("Image comes from", PushSimulation.imageHost)
                Text(
                    "Serve an image at /media/sample.png on the host's port 9099 for it to load; without it the notification " +
                        "still shows, without its picture.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TradeDemoColors.TextSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** A simulate button, so the three read the same. */
@Composable
private fun SimulateButton(label: String, payload: () -> Map<String, String>, onSent: () -> Unit) {
    OutlinedButton(
        onClick = {
            PushSimulator.post(payload())
            onSent()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    ) {
        Text(label)
    }
}

/** A delivery id per simulated push, so each one is its own notification and its own receipt. */
@OptIn(ExperimentalUuidApi::class)
private fun delivery(): String = "sim-" + Uuid.random().toString().take(8)
