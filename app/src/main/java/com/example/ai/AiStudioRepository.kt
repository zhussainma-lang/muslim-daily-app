package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "AiStudioRepository"

enum class LyriaModelOption(val modelId: String, val label: String, val durationHint: String) {
    CLIP_30S("lyria-3-clip-preview", "30s Serene Clip", "lyria-3-clip-preview • Up to 30s"),
    PRO_FULL("lyria-3-pro-preview", "Full-Length Track", "lyria-3-pro-preview • Full track")
}

data class GeneratedAudioTrack(
    val file: File,
    val title: String,
    val modelUsed: String,
    val mimeType: String
)

class AiStudioRepository(private val context: Context) {

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val lyriaClipModel by lazy {
        Firebase.ai.generativeModel(
            modelName = LyriaModelOption.CLIP_30S.modelId
        )
    }

    private val lyriaProModel by lazy {
        Firebase.ai.generativeModel(
            modelName = LyriaModelOption.PRO_FULL.modelId
        )
    }

    suspend fun generateImage(prompt: String): Bitmap {
        val response = imageModel.generateContent(prompt)
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("The model did not return an image. Please refine your prompt.")
    }

    suspend fun editImage(inputBitmap: Bitmap, editInstruction: String): Bitmap {
        val response = imageModel.generateContent(
            content {
                image(inputBitmap)
                text(editInstruction)
            }
        )
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("The model did not return an edited image.")
    }

    suspend fun generateMusic(
        prompt: String,
        option: LyriaModelOption
    ): GeneratedAudioTrack {
        val model = when (option) {
            LyriaModelOption.CLIP_30S -> lyriaClipModel
            LyriaModelOption.PRO_FULL -> lyriaProModel
        }
        val response = model.generateContent(prompt)
        val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
        val audioPart = parts.filterIsInstance<InlineDataPart>().firstOrNull {
            it.mimeType.startsWith("audio/") || it.inlineData.isNotEmpty()
        } ?: throw IllegalStateException(
            response.text?.takeIf { it.isNotBlank() }
                ?: "No audio stream returned by ${option.modelId}."
        )

        val ext = when {
            audioPart.mimeType.contains("wav", ignoreCase = true) -> "wav"
            audioPart.mimeType.contains("ogg", ignoreCase = true) -> "ogg"
            else -> "mp3"
        }
        val outFile = withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "muslim_daily_lyria_${System.currentTimeMillis()}.$ext")
            file.writeBytes(audioPart.inlineData)
            file
        }
        Log.d(TAG, "Generated ${outFile.length()} bytes (${audioPart.mimeType}) via ${option.modelId}")
        return GeneratedAudioTrack(
            file = outFile,
            title = prompt.take(48),
            modelUsed = option.modelId,
            mimeType = audioPart.mimeType
        )
    }
}
