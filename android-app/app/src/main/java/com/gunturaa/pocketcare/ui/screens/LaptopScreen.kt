package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun LaptopScreen(
    state: PocketUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onTriggerLaptopAction: (String, Map<String, Any>) -> Unit,
    onPushClipboard: () -> Unit,
    onPullClipboard: () -> Unit,
    onPickFileForLaptop: () -> Unit
) {
    val colors = LocalPocketColors.current
    var musicQuery by remember { mutableStateOf("") }
    var volumeLevel by remember { mutableFloatStateOf(65f) }
    var brightnessLevel by remember { mutableFloatStateOf(75f) }
    val busy = state.isRunningLinuxAction
    val connected = state.linuxConfig.isConfigured

    // Exact dark obsidian surface feel inspired by 06-remote-laptop-dark.webp
    val darkCard = Color(0xFF121216)
    val darkBorder = Color(0xFF26262F)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(if (colors.isDark) colors.bg else Color(0xFF0A0A0D)),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Subpage back row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(darkCard)
                        .border(1.dp, darkBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "REMOTE LAPTOP",
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF9A9AA2)
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(darkCard)
                        .border(1.dp, darkBorder, CircleShape)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Text("···", color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // 1. Editorial Headline ("Mint-mu dalam genggaman.")
        item {
            Text(
                text = tr("Mint-mu dalam\ngenggaman.", "Your Linux Mint\nin your hand."),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
        }

        // 2. Laptop Status Hero Card (exact match to 06-remote-laptop-dark.webp!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(darkCard)
                    .border(1.dp, darkBorder, RoundedCornerShape(24.dp))
                    .clickable {
                        if (connected) onTriggerLaptopAction("system_status", emptyMap()) else onOpenSettings()
                    }
                    .padding(18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1B1B22))
                                .border(1.dp, darkBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("PC", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Laptop ${state.userName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (connected) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                                )
                                Text(
                                    text = if (connected) tr("Terhubung, Wi-Fi", "Connected, Wi-Fi") else tr("Belum diatur", "Not configured"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFA0A0A8)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, darkBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (busy) "..." else if (connected) "Cek" else tr("Atur", "Setup"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = darkBorder)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (connected) {
                            tr("Linux Agent aktif · Ketuk kartu untuk cek CPU, RAM & Baterai", "Linux Agent ready · Tap card to query CPU, RAM & Battery")
                        } else {
                            tr("Ketuk untuk memasukkan URL & Token Linux Agent di Pengaturan", "Tap to configure Linux Agent URL & Token in Settings")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9A9AA2)
                    )
                }
            }
        }

        // 3. 2x2 Quick Action & Volume Tiles (exact match to 06-remote-laptop-dark.webp!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LaptopDarkTile(
                    badge = "LOCK",
                    title = tr("Kunci Layar", "Lock Screen"),
                    enabled = !busy,
                    onClick = { onTriggerLaptopAction("lock_screen", emptyMap()) },
                    modifier = Modifier.weight(1f)
                )
                LaptopDarkTile(
                    badge = "SHOT",
                    title = "Screenshot",
                    enabled = !busy,
                    onClick = { onTriggerLaptopAction("screenshot", emptyMap()) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Volume Slider Tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(darkCard)
                        .border(1.dp, darkBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Volume", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${volumeLevel.toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA0A0A8))
                        }
                        Slider(
                            value = volumeLevel,
                            onValueChange = { volumeLevel = it },
                            onValueChangeFinished = {
                                onTriggerLaptopAction("set_volume", mapOf("value" to volumeLevel.toInt()))
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0xFF2C2C36)
                            )
                        )
                    }
                }

                // Interactive Brightness Slider Tile (exact match to 06-remote-laptop-dark.webp!)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(darkCard)
                        .border(1.dp, darkBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr("Kecerahan", "Brightness"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${brightnessLevel.toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA0A0A8))
                        }
                        Slider(
                            value = brightnessLevel,
                            onValueChange = { brightnessLevel = it },
                            onValueChangeFinished = {
                                onTriggerLaptopAction("set_brightness", mapOf("value" to brightnessLevel.toInt()))
                            },
                            valueRange = 10f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0xFF2C2C36)
                            )
                        )
                    }
                }
            }
        }

        // Slide, Media & Auto-Shutdown quick strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniDarkPill("<< Slide", !busy, { onTriggerLaptopAction("slide_prev", emptyMap()) }, Modifier.weight(1f))
                MiniDarkPill("Play/Pause", !busy, { onTriggerLaptopAction("media_play_pause", emptyMap()) }, Modifier.weight(1f))
                MiniDarkPill("Slide >>", !busy, { onTriggerLaptopAction("slide_next", emptyMap()) }, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniDarkPill(tr("Mati 30m", "Off 30m"), !busy, { onTriggerLaptopAction("shutdown_timer", mapOf("minutes" to 30)) }, Modifier.weight(1f))
                MiniDarkPill(tr("Mati 60m", "Off 60m"), !busy, { onTriggerLaptopAction("shutdown_timer", mapOf("minutes" to 60)) }, Modifier.weight(1f))
                MiniDarkPill(tr("Batal Mati", "Cancel Off"), !busy, { onTriggerLaptopAction("cancel_shutdown", emptyMap()) }, Modifier.weight(1f))
            }
        }

        // 4. Signature High-Contrast Cream Callout Card: "Kirim file ke laptop" (exact match to 06-remote-laptop-dark.webp!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFF4F1EA))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("Kirim file ke laptop", "Send file to laptop"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111113)
                    )
                    Text(
                        text = tr("Langsung muncul di folder Unduhan Linux Mint", "Appears straight inside your Linux Downloads folder"),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5A5854)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF0E0E10))
                                .clickable(enabled = !busy, onClick = onPickFileForLaptop)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tr("Pilih File", "Pick File"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.dp, Color(0xFF111113).copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                                .clickable(enabled = !busy, onClick = onPushClipboard)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("HP -> PC", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF111113))
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.dp, Color(0xFF111113).copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                                .clickable(enabled = !busy, onClick = onPullClipboard)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("PC -> HP", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF111113))
                        }
                    }
                }
            }
        }

        // 5. Music YouTube/Spotify + Apps + Boss Key
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(darkCard)
                    .border(1.dp, darkBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Putar Musik & Buka Aplikasi", "Play Music & Launch Apps"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    OutlinedTextField(
                        value = musicQuery,
                        onValueChange = { musicQuery = it },
                        placeholder = { Text(tr("Judul lagu YouTube / Spotify...", "Song title for YouTube / Spotify..."), color = Color(0xFF8A8A94)) },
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniDarkPill("YouTube", !busy && musicQuery.isNotBlank(), {
                            onTriggerLaptopAction("play_music", mapOf("query" to musicQuery.trim()))
                        }, Modifier.weight(1f), highlight = true)
                        MiniDarkPill("Spotify", !busy, {
                            val q = if (musicQuery.isNotBlank()) "spotify ${musicQuery.trim()}" else "spotify"
                            onTriggerLaptopAction("play_music", mapOf("query" to q))
                        }, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniDarkPill("Chrome", !busy, { onTriggerLaptopAction("open_app", mapOf("app" to "chrome")) }, Modifier.weight(1f))
                        MiniDarkPill("Terminal", !busy, { onTriggerLaptopAction("open_app", mapOf("app" to "terminal")) }, Modifier.weight(1f))
                        MiniDarkPill("VS Code", !busy, { onTriggerLaptopAction("open_app", mapOf("app" to "code")) }, Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF3A1619))
                            .border(1.dp, Color(0xFFF87171).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable(enabled = !busy) { onTriggerLaptopAction("boss_key", emptyMap()) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("Boss Key (Mute & Kunci Layar)", "Boss Key (Mute & Lock)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaptopDarkTile(
    badge: String,
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF121216))
            .border(1.dp, Color(0xFF26262F), RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(badge, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFA0A0A8))
                Text("->", fontSize = 13.sp, color = Color(0xFFA0A0A8))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun MiniDarkPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlight) Color.White else Color(0xFF1C1C23))
            .border(1.dp, Color(0xFF2E2E38), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) Color(0xFF0E0E10) else Color.White
        )
    }
}
