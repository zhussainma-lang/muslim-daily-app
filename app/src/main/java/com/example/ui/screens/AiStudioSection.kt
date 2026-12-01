package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.GeneratedAudioTrack
import com.example.ai.LyriaModelOption
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.viewmodel.ImageStudioUiState
import com.example.ui.viewmodel.MusicStudioUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioSection(
    imageState: ImageStudioUiState,
    musicState: MusicStudioUiState,
    onGenerateImage: (String) -> Unit,
    onEditImage: (Bitmap, String) -> Unit,
    onGenerateMusic: (String, LyriaModelOption) -> Unit,
    onPlayTrack: (GeneratedAudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var artPrompt by rememberSaveable {
        mutableStateOf("Golden crescent moon over a serene emerald mosque courtyard at twilight, Islamic geometric border, warm lantern light")
    }
    var pickedPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var musicPrompt by rememberSaveable {
        mutableStateOf("Peaceful oud and soft ney flute ambient meditation with gentle evening rain, 70 BPM, serene atmosphere")
    }
    var selectedLyriaOption by rememberSaveable { mutableStateOf(LyriaModelOption.CLIP_30S) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                pickedPhoto = bmp
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Section 1: Create & Edit Images with gemini-nano-banana-2.1
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Islamic Art & Card Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
                            )
                            Text(
                                text = "Create or edit art • gemini-nano-banana-2.1",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Jummah Mubarak greeting card with emerald & gold filigree" to "Jummah Card",
                            "Ramadan lantern glowing under starry desert night sky" to "Ramadan Lantern",
                            "Add warm golden sunset lighting and Islamic geometric frame" to "Golden Edit"
                        ).forEach { (promptText, chipLabel) ->
                            AssistChip(
                                onClick = { artPrompt = promptText },
                                label = { Text(chipLabel) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = artPrompt,
                        onValueChange = { artPrompt = it },
                        label = { Text("Describe artwork or edit instruction") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_image_prompt_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_photo_to_edit_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pickedPhoto != null) "Change Photo" else "Pick Photo")
                        }

                        Button(
                            onClick = {
                                val currentPhoto = pickedPhoto
                                if (currentPhoto != null) {
                                    onEditImage(currentPhoto, artPrompt)
                                } else {
                                    onGenerateImage(artPrompt)
                                }
                            },
                            enabled = imageState !is ImageStudioUiState.Loading && artPrompt.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_image_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pickedPhoto != null) "Edit Photo" else "Create Art")
                        }
                    }

                    if (pickedPhoto != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = pickedPhoto!!.asImageBitmap(),
                                contentDescription = "Selected photo to edit",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = "Photo selected for editing",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            AssistChip(
                                onClick = { pickedPhoto = null },
                                label = { Text("Clear") }
                            )
                        }
                    }

                    when (imageState) {
                        is ImageStudioUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Synthesizing artwork with Nano Banana 2.1 (may take 30-60s)...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        is ImageStudioUiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Image(
                                    bitmap = imageState.bitmap.asImageBitmap(),
                                    contentDescription = imageState.promptUsed,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .testTag("generated_ai_image")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onEditImage(imageState.bitmap, artPrompt) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("edit_generated_image_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Refine with Prompt")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "Created in Muslim Daily Studio: ${imageState.promptUsed}")
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share"))
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }
                        is ImageStudioUiState.Error -> {
                            Text(
                                text = "Error: ${imageState.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("image_studio_error")
                            )
                        }
                        is ImageStudioUiState.Idle -> {
                            Text(
                                text = "Enter a prompt above to generate custom Islamic calligraphy, Eid/Jummah greeting cards, or edit a photo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Music & Ambient Soundscape Generator (lyria-3-clip-preview / lyria-3-pro-preview)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Serene Soundscape Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
                            )
                            Text(
                                text = selectedLyriaOption.durationHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LyriaModelOption.entries.forEach { option ->
                            FilterChip(
                                selected = selectedLyriaOption == option,
                                onClick = { selectedLyriaOption = option },
                                label = { Text(option.label) },
                                modifier = Modifier.testTag("lyria_option_${option.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = musicPrompt,
                        onValueChange = { musicPrompt = it },
                        label = { Text("Describe mood, instruments, and tempo") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lyria_prompt_input")
                    )

                    Button(
                        onClick = { onGenerateMusic(musicPrompt, selectedLyriaOption) },
                        enabled = musicState !is MusicStudioUiState.Loading && musicPrompt.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_music_button")
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Soundscape")
                    }

                    when (musicState) {
                        is MusicStudioUiState.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Composing audio with ${selectedLyriaOption.modelId}...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        is MusicStudioUiState.Success -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ready: ${musicState.track.title}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${musicState.track.modelUsed} • ${musicState.track.mimeType}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onPlayTrack(musicState.track) },
                                    modifier = Modifier.testTag("play_generated_track_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play generated audio")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Play")
                                }
                            }
                        }
                        is MusicStudioUiState.Error -> {
                            Text(
                                text = "Error: ${musicState.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("music_studio_error")
                            )
                        }
                        is MusicStudioUiState.Idle -> {
                            Text(
                                text = "Generate calming reflection soundscapes using Lyria 30s clips or full tracks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
