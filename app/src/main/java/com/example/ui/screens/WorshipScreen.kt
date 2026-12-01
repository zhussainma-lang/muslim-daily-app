package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.domain.model.SurahInfo
import com.example.domain.model.TasbeehPreset
import com.example.ui.theme.ArabicAmiriFamily
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.theme.MonoClockFamily
import com.example.ui.util.TimeFormatters

@Composable
fun WorshipScreen(
    surahs: List<SurahInfo>,
    audioState: AudioPlaybackState,
    tasbeehPresets: List<TasbeehPreset>,
    imageStudioState: com.example.ui.viewmodel.ImageStudioUiState,
    musicStudioState: com.example.ui.viewmodel.MusicStudioUiState,
    onPlaySurah: (SurahInfo) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekAudio: (Long) -> Unit,
    onNextSurah: () -> Unit,
    onPrevSurah: () -> Unit,
    onIncrementTasbeeh: (TasbeehPreset) -> Unit,
    onResetTasbeeh: (TasbeehPreset) -> Unit,
    onUpdateTasbeehTarget: (Long, Int) -> Unit,
    onAddCustomDhikr: (String, String, String, Int) -> Unit,
    onDeleteCustomDhikr: (Long) -> Unit,
    onGenerateImage: (String) -> Unit,
    onEditImage: (android.graphics.Bitmap, String) -> Unit,
    onGenerateMusic: (String, com.example.ai.LyriaModelOption) -> Unit,
    onPlayGeneratedTrack: (com.example.ai.GeneratedAudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier.testTag("worship_tab_quran")
            ) {
                Text(stringResource(R.string.tab_quran_player))
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier.testTag("worship_tab_tasbeeh")
            ) {
                Text(stringResource(R.string.tab_tasbeeh))
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier.testTag("worship_tab_studio")
            ) {
                Text(stringResource(R.string.tab_ai_studio))
            }
        }

        if (audioState.customTrackTitle != null) {
            ActiveCustomAudioBar(
                audioState = audioState,
                onTogglePlayPause = onTogglePlayPause,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        AnimatedContent(targetState = selectedTab, label = "worship_tab_content") { tab ->
            when (tab) {
                0 -> QuranPlayerSection(
                    surahs = surahs,
                    audioState = audioState,
                    onPlaySurah = onPlaySurah,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekAudio = onSeekAudio,
                    onNextSurah = onNextSurah,
                    onPrevSurah = onPrevSurah
                )
                1 -> TasbeehCounterSection(
                    presets = tasbeehPresets,
                    onIncrement = onIncrementTasbeeh,
                    onReset = onResetTasbeeh,
                    onUpdateTarget = onUpdateTasbeehTarget,
                    onAddCustom = onAddCustomDhikr,
                    onDeleteCustom = onDeleteCustomDhikr
                )
                else -> AiStudioSection(
                    imageState = imageStudioState,
                    musicState = musicStudioState,
                    onGenerateImage = onGenerateImage,
                    onEditImage = onEditImage,
                    onGenerateMusic = onGenerateMusic,
                    onPlayTrack = onPlayGeneratedTrack
                )
            }
        }
    }
}

@Composable
private fun ActiveCustomAudioBar(
    audioState: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = audioState.customTrackTitle.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onTogglePlayPause) {
                Icon(
                    imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (audioState.isPlaying) "Pause audio" else "Play audio"
                )
            }
        }
    }
}

@Composable
private fun QuranPlayerSection(
    surahs: List<SurahInfo>,
    audioState: AudioPlaybackState,
    onPlaySurah: (SurahInfo) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekAudio: (Long) -> Unit,
    onNextSurah: () -> Unit,
    onPrevSurah: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(surahs, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) surahs
        else surahs.filter {
            it.englishName.lowercase().contains(q) ||
                it.englishTranslation.lowercase().contains(q) ||
                it.number.toString() == q
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (audioState.currentSurah != null) {
            ActiveAudioPlayerCard(
                audioState = audioState,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeekAudio,
                onNext = onNextSurah,
                onPrev = onPrevSurah,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search Surah by name or number...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("surah_search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.number }) { surah ->
                val isCurrent = audioState.currentSurah?.number == surah.number
                val isPlayingThis = isCurrent && audioState.isPlaying

                Surface(
                    onClick = { onPlaySurah(surah) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_item_${surah.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = surah.number.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoClockFamily),
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surah.englishName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${surah.englishTranslation} • ${surah.ayahCount} Ayahs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = surah.nameArabic,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = ArabicAmiriFamily),
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrent && audioState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlayingThis) "Pause Surah" else "Play Surah",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ActiveAudioPlayerCard(
    audioState: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surah = audioState.currentSurah ?: return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_audio_player_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "${surah.number}. ${surah.englishName}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayCinzelFamily),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.reciter_name),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = surah.nameArabic,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = ArabicAmiriFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (audioState.errorMessage != null) {
                Text(
                    text = audioState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            val duration = audioState.durationMs.coerceAtLeast(1L)
            Slider(
                value = audioState.positionMs.toFloat().coerceIn(0f, duration.toFloat()),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..duration.toFloat(),
                enabled = !audioState.isBuffering && audioState.durationMs > 0
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeFormatters.formatAudioDuration(audioState.positionMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoClockFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous Surah")
                    }
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (audioState.isBuffering) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next Surah")
                    }
                }

                Text(
                    text = TimeFormatters.formatAudioDuration(audioState.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoClockFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TasbeehCounterSection(
    presets: List<TasbeehPreset>,
    onIncrement: (TasbeehPreset) -> Unit,
    onReset: (TasbeehPreset) -> Unit,
    onUpdateTarget: (Long, Int) -> Unit,
    onAddCustom: (String, String, String, Int) -> Unit,
    onDeleteCustom: (Long) -> Unit
) {
    var selectedPresetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val activePreset = presets.find { it.id == selectedPresetId } ?: presets.firstOrNull()
    val haptics = LocalHapticFeedback.current

    if (activePreset == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var pulseTrigger by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pulseTrigger) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        finishedListener = { pulseTrigger = false },
        label = "tasbeeh_pulse"
    )

    val progress = if (activePreset.targetCount > 0) {
        (activePreset.currentCount.toFloat() / activePreset.targetCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets, key = { it.id }) { preset ->
                    FilterChip(
                        selected = preset.id == activePreset.id,
                        onClick = { selectedPresetId = preset.id },
                        label = { Text(preset.transliteration) },
                        trailingIcon = if (preset.isCustom) {
                            {
                                IconButton(
                                    onClick = { onDeleteCustom(preset.id) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete custom dhikr",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { showAddDialog = true },
                        label = { Text("Add Custom") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add custom dhikr",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("add_custom_dhikr_chip")
                    )
                }
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = activePreset.arabicText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = ArabicAmiriFamily,
                        fontSize = 34.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = activePreset.transliteration,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = activePreset.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

            Box(
                modifier = Modifier
                    .size(230.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable {
                        pulseTrigger = true
                        val willComplete = activePreset.targetCount > 0 &&
                            (activePreset.currentCount + 1) >= activePreset.targetCount
                        haptics.performHapticFeedback(
                            if (willComplete) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                        onIncrement(activePreset)
                    }
                    .testTag("tasbeeh_tap_ring"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = activePreset.currentCount.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MonoClockFamily,
                            fontSize = 52.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("tasbeeh_count_text")
                    )
                    Text(
                        text = if (activePreset.targetCount > 0) "of ${activePreset.targetCount}" else "Unlimited • Tap",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.tasbeeh_target)}:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(33, 99, 100, 0).forEach { target ->
                    FilterChip(
                        selected = activePreset.targetCount == target,
                        onClick = { onUpdateTarget(activePreset.id, target) },
                        label = { Text(if (target == 0) "∞" else target.toString()) }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.tasbeeh_lifetime),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${activePreset.lifetimeCount} • ${activePreset.completedRounds} rounds",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoClockFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    TextButton(
                        onClick = { onReset(activePreset) },
                        modifier = Modifier.testTag("tasbeeh_reset_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.tasbeeh_reset))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddDialog) {
        AddCustomDhikrDialog(
            onDismiss = { showAddDialog = false },
            onSave = { arabic, translit, meaning, target ->
                onAddCustom(arabic, translit, meaning, target)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomDhikrDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int) -> Unit
) {
    var arabic by remember { mutableStateOf("") }
    var translit by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var target by remember { mutableIntStateOf(33) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_custom_dhikr)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = translit,
                    onValueChange = { translit = it },
                    label = { Text("Dhikr Name / Transliteration*") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text("Arabic Text (optional)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Meaning (optional)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(33, 99, 100).forEach { t ->
                        FilterChip(
                            selected = target == t,
                            onClick = { target = t },
                            label = { Text(t.toString()) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (translit.isNotBlank()) {
                        onSave(arabic.trim(), translit.trim(), meaning.trim(), target)
                    }
                },
                enabled = translit.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
