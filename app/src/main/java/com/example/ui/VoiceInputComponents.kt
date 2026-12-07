package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MAX_USER_INPUT_CHARS
import java.util.Locale

internal fun buildSpeechPromptIntent(promptHint: String): Intent {
    return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        putExtra(RecognizerIntent.EXTRA_PROMPT, promptHint)
    }
}

internal fun extractSpokenResult(resultCode: Int, data: Intent?): String? {
    if (resultCode != Activity.RESULT_OK || data == null) return null
    return data
        .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

internal fun appendSpokenTranscript(
    existingText: String,
    spokenText: String,
    maxChars: Int = MAX_USER_INPUT_CHARS
): String {
    val cleanSpoken = spokenText.trim()
    if (cleanSpoken.isEmpty()) return existingText.take(maxChars)
    val merged = if (existingText.isBlank()) {
        cleanSpoken
    } else if (existingText.endsWith(" ") || existingText.endsWith("\n")) {
        "$existingText$cleanSpoken"
    } else {
        "$existingText $cleanSpoken"
    }
    return merged.take(maxChars)
}

/**
 * Lightweight Material 3 voice dictation button that launches the system speech prompt
 * via [RecognizerIntent.ACTION_RECOGNIZE_SPEECH] and [ActivityResultContracts.StartActivityForResult],
 * avoiding custom SpeechRecognizer lifecycle or RecognitionListener callbacks.
 */
@Composable
fun VoiceInputButton(
    onSpokenText: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    promptHint: String? = null,
    contentDescription: String? = null,
    testTag: String = "voice_input_button",
    onUnavailable: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedPrompt = promptHint ?: stringResource(R.string.voice_input_prompt_default)
    val resolvedDescription = contentDescription ?: stringResource(R.string.voice_input_content_description)
    val unavailableMsg = stringResource(R.string.voice_input_unavailable)

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val transcript = extractSpokenResult(activityResult.resultCode, activityResult.data)
        if (transcript != null) {
            onSpokenText(transcript)
        }
    }

    FilledTonalIconButton(
        onClick = {
            try {
                speechLauncher.launch(buildSpeechPromptIntent(resolvedPrompt))
            } catch (_: ActivityNotFoundException) {
                if (onUnavailable != null) {
                    onUnavailable(unavailableMsg)
                } else {
                    Toast.makeText(context, unavailableMsg, Toast.LENGTH_SHORT).show()
                }
            }
        },
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = resolvedDescription
        )
    }
}
