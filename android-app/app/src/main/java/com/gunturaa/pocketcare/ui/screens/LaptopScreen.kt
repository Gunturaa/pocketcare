package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun LaptopScreen(
    state: PocketUiState,
    onOpenSettings: () -> Unit,
    onTriggerLaptopAction: (String, Map<String, Any>) -> Unit,
    onPushClipboard: () -> Unit,
    onPullClipboard: () -> Unit,
    onPickFileForLaptop: () -> Unit
) {
    val colors = LocalPocketColors.current
    var musicQuery by remember { mutableStateOf("") }
    val busy = state.isRunningLinuxAction
    val connected = state.linuxConfig.isConfigured

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorialEyebrow(text = "LAPTOP LINUX")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Kontrol\nlaptopmu.", "Control\nyour laptop."),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
            }
        }

        // Laptop Connection Hero Card
        item {
            PocketCard(radius = 24.dp, padding = 20.dp, inverted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Laptop Linux", "Linux Laptop"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onInvertedPrimary
                    )
                    StatusTag(
                        label = if (connected) tr("Siap", "Ready") else tr("Belum diatur", "Not set"),
                        kind = if (connected) StampKind.SUCCESS else StampKind.WARNING
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (connected) {
                        PrimaryActionButton(
                            text = if (busy) tr("Memproses...", "Working...") else tr("Cek Status", "Check Status"),
                            onInverted = true,
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("system_status", emptyMap()) },
                            modifier = Modifier.weight(1.2f)
                        )
                        SecondaryActionButton(
                            text = tr("Atur", "Settings"),
                            onInverted = true,
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(0.8f)
                        )
                    } else {
                        PrimaryActionButton(
                            text = tr("Hubungkan Laptop di Atur", "Connect Laptop in Settings"),
                            onInverted = true,
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Music & Volume Control Card
        item {
            SectionHeader(title = tr("Musik & Volume", "Music & Volume"))
        }
        item {
            PocketCard(radius = 20.dp, padding = 16.dp) {
                OutlinedTextField(
                    value = musicQuery,
                    onValueChange = { musicQuery = it },
                    placeholder = { Text(tr("Judul lagu untuk YouTube / Spotify...", "Song title for YouTube / Spotify...")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (musicQuery.isNotBlank() && !busy) {
                                onTriggerLaptopAction("play_music", mapOf("query" to musicQuery.trim()))
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryActionButton(
                        text = "YouTube",
                        enabled = !busy && musicQuery.isNotBlank(),
                        onClick = { onTriggerLaptopAction("play_music", mapOf("query" to musicQuery.trim())) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "Spotify",
                        enabled = !busy,
                        onClick = {
                            val q = if (musicQuery.isNotBlank()) "spotify ${musicQuery.trim()}" else "spotify"
                            onTriggerLaptopAction("play_music", mapOf("query" to q))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryActionButton(
                        text = "Prev",
                        enabled = !busy,
                        onClick = { onTriggerLaptopAction("media_prev", emptyMap()) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "Play/Pause",
                        enabled = !busy,
                        onClick = { onTriggerLaptopAction("media_play_pause", emptyMap()) },
                        modifier = Modifier.weight(1.3f)
                    )
                    SecondaryActionButton(
                        text = "Next",
                        enabled = !busy,
                        onClick = { onTriggerLaptopAction("media_next", emptyMap()) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (vol in listOf(0, 40, 75, 100)) {
                        SecondaryActionButton(
                            text = if (vol == 0) "Mute" else "$vol%",
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("set_volume", mapOf("value" to vol)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Remote Actions
        item {
            SectionHeader(title = tr("Kontrol Cepat", "Quick Controls"))
        }
        item {
            PocketCard(radius = 20.dp, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryActionButton(
                            text = "Screenshot",
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("screenshot", emptyMap()) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = tr("Kunci Layar", "Lock Screen"),
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("lock_screen", emptyMap()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryActionButton(
                            text = tr("Slide Mundur", "Prev Slide"),
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("slide_prev", emptyMap()) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = tr("Slide Maju", "Next Slide"),
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("slide_next", emptyMap()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryActionButton(
                            text = "Chrome",
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("open_app", mapOf("app" to "chrome")) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = "Terminal",
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("open_app", mapOf("app" to "terminal")) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = "VS Code",
                            enabled = !busy,
                            onClick = { onTriggerLaptopAction("open_app", mapOf("app" to "code")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SecondaryActionButton(
                        text = tr("Boss Key (Mute & Kunci)", "Boss Key (Mute & Lock)"),
                        danger = true,
                        enabled = !busy,
                        onClick = { onTriggerLaptopAction("boss_key", emptyMap()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Clipboard & File Transfer
        item {
            SectionHeader(title = tr("Clipboard & File", "Clipboard & Files"))
        }
        item {
            PocketCard(radius = 20.dp, padding = 16.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = tr("HP -> Laptop", "Phone -> Laptop"),
                        enabled = !busy,
                        onClick = onPushClipboard,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = tr("Laptop -> HP", "Laptop -> Phone"),
                        enabled = !busy,
                        onClick = onPullClipboard,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                PrimaryActionButton(
                    text = tr("Kirim File ke Laptop", "Send File to Laptop"),
                    enabled = !busy,
                    onClick = onPickFileForLaptop,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
