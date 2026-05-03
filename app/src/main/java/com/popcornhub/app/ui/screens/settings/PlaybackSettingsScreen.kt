package com.popcornhub.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.data.DataStoreManager
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.launch

@Composable
fun PlaybackSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val dataStore = remember { DataStoreManager(context) }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Collect settings as state
    val hardwareAcceleration by dataStore.hardwareAcceleration.collectAsState(initial = true)
    val autoplayNext by dataStore.autoplayNext.collectAsState(initial = true)
    val audioBoost by dataStore.audioBoost.collectAsState(initial = false)
    val bufferSize by dataStore.bufferSize.collectAsState(initial = "medium")

    // Dialog states
    var showBufferDialog by remember { mutableStateOf(false) }

    val bufferOptions = listOf("small" to "Small (Fast Start)", "medium" to "Medium (Balanced)", "large" to "Large (Smooth Playback)")

    Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Dark overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { navController.popBackStack() }
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Playback Settings",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Customize playback behavior",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
            ) {
                // Playback Behavior Section
                SectionHeader("Playback")
                Spacer(modifier = Modifier.height(8.dp))

                SettingCard(
                    icon = Icons.Default.Speed,
                    label = "Buffer Size",
                    value = bufferOptions.find { it.first == bufferSize }?.second ?: bufferSize,
                    onClick = { showBufferDialog = true }
                )

                ToggleCard(
                    icon = Icons.Default.Memory,
                    label = "Hardware Acceleration",
                    checked = hardwareAcceleration,
                    onCheckedChange = {
                        coroutineScope.launch { dataStore.saveHardwareAcceleration(it) }
                    }
                )

                ToggleCard(
                    icon = Icons.Default.VolumeUp,
                    label = "Audio Boost / Normalization",
                    checked = audioBoost,
                    onCheckedChange = {
                        coroutineScope.launch { dataStore.saveAudioBoost(it) }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                SectionHeader("Behavior")
                Spacer(modifier = Modifier.height(8.dp))

                ToggleCard(
                    icon = Icons.Default.SkipNext,
                    label = "Auto-play Next Episode",
                    checked = autoplayNext,
                    onCheckedChange = {
                        coroutineScope.launch { dataStore.saveAutoplayNext(it) }
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Buffer Dialog
    SelectionDialog(
        show = showBufferDialog,
        title = "Buffer Size",
        options = bufferOptions,
        selected = bufferSize,
        onSelect = {
            coroutineScope.launch { dataStore.saveBufferSize(it) }
            showBufferDialog = false
        },
        onDismiss = { showBufferDialog = false }
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = Orange,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Orange.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Orange,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(value, color = Color.Gray, fontSize = 13.sp)
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Navigate",
                tint = Color.Gray.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ToggleCard(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Orange.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Orange,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Orange,
                    checkedTrackColor = Orange.copy(alpha = 0.5f),
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
                )
            )
        }
    }
}

@Composable
private fun SelectionDialog(
    show: Boolean,
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (show) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    options.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(key) }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = Color.White, fontSize = 16.sp)
                            if (key == selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Orange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Orange)
                }
            },
            backgroundColor = Color(0xFF1A1A1A)
        )
    }
}
