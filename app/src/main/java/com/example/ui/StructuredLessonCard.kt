package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatEntry
import com.example.data.MAX_USER_INPUT_CHARS
import com.example.ui.theme.AcademyTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StructuredLessonCard(
    entry: ChatEntry.StructuredLesson,
    isLatestLesson: Boolean,
    isGenerating: Boolean,
    onSubmitCheckpoint: (entryId: String, moduleNumber: Int, answer: String) -> Unit,
    onLoadPromptToSandbox: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lesson = entry.lesson
    var checkpointInput by rememberSaveable(entry.id) { mutableStateOf("") }
    val spokenLessonSummary = buildString {
        if (!lesson.feedbackOnPreviousAnswer.isNullOrBlank()) {
            append("Instructor feedback: ").append(lesson.feedbackOnPreviousAnswer).append(". ")
        }
        append("Module ${lesson.moduleNumber}: ${lesson.moduleTitle}. ")
        append(lesson.coreConcept).append(" ")
        lesson.keyRules.forEachIndexed { index, rule ->
            append("Rule ${index + 1}: $rule. ")
        }
        if (lesson.exampleScenario.isNotBlank()) {
            append("Example: ${lesson.exampleScenario}. ")
        }
        append("Checkpoint: ${lesson.checkpointPrompt}")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("structured_lesson_card_m${lesson.moduleNumber}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Feedback Banner (only rendered when evaluating a previous checkpoint / guardrail notice)
        if (!lesson.feedbackOnPreviousAnswer.isNullOrBlank()) {
            val isPass = lesson.checkpointPassed
            val bannerBg = if (isPass) AcademyTheme.colors.toolContainer else AcademyTheme.colors.ruleContainer
            val bannerFg = if (isPass) AcademyTheme.colors.onToolContainer else AcademyTheme.colors.onRuleContainer
            val bannerBorder = if (isPass) AcademyTheme.colors.toolAccent else AcademyTheme.colors.ruleAccent

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bannerBg,
                border = BorderStroke(1.2.dp, bannerBorder.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("lesson_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (isPass) Icons.Rounded.CheckCircle else Icons.Rounded.PendingActions,
                        contentDescription = null,
                        tint = bannerFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isPass) "CHECKPOINT PASSED" else "INSTRUCTOR FEEDBACK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = bannerFg
                        )
                        Text(
                            text = lesson.feedbackOnPreviousAnswer,
                            style = MaterialTheme.typography.bodySmall,
                            color = bannerFg
                        )
                    }
                }
            }
        }

        // 2. Main Multi-Card Lesson Container
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, AcademyTheme.colors.llmAccent.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Module pill + Title + Pass/Active Status Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = AcademyTheme.colors.llmAccent,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AcademyTheme.colors.onLlmAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "MODULE ${lesson.moduleNumber} OF 7",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AcademyTheme.colors.onLlmAccent
                                )
                            }
                        }
                    }

                    ReadAloudButton(
                        textToSpeak = spokenLessonSummary,
                        compact = true,
                        testTag = "lesson_read_aloud_button_${entry.id}"
                    )
                }

                Text(
                    text = lesson.moduleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )

                // Core Concept Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = AcademyTheme.colors.llmAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "CORE CONCEPT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.llmAccent
                            )
                        }
                        Text(
                            text = lesson.coreConcept,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Key Rules Checklist Card
                if (lesson.keyRules.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Rule,
                                    contentDescription = null,
                                    tint = AcademyTheme.colors.toolAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "KEY RULES CHECKLIST",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AcademyTheme.colors.toolAccent
                                )
                            }
                            lesson.keyRules.forEach { rule ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AcademyTheme.colors.toolAccent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(15.dp)
                                    )
                                    Text(
                                        text = rule,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Example Blockquote Card
                if (lesson.exampleScenario.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AcademyTheme.colors.ruleContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AcademyTheme.colors.ruleAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                                    .background(AcademyTheme.colors.ruleAccent)
                            )
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FormatQuote,
                                        contentDescription = null,
                                        tint = AcademyTheme.colors.onRuleContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "EXAMPLE SCENARIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AcademyTheme.colors.onRuleContainer
                                    )
                                }
                                Text(
                                    text = lesson.exampleScenario,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AcademyTheme.colors.onRuleContainer
                                )
                            }
                        }
                    }
                }

                // Dedicated Checkpoint Submission Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AcademyTheme.colors.llmContainer,
                    border = BorderStroke(1.dp, AcademyTheme.colors.llmAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                tint = AcademyTheme.colors.onLlmContainer,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "HANDS-ON CHECKPOINT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.onLlmContainer
                            )
                        }
                        Text(
                            text = lesson.checkpointPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = AcademyTheme.colors.onLlmContainer
                        )

                        if (entry.submittedAnswer != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "YOUR SUBMITTED RESPONSE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = entry.submittedAnswer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (lesson.moduleNumber >= 2) {
                                        OutlinedButton(
                                            onClick = { onLoadPromptToSandbox(entry.submittedAnswer) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("copy_checkpoint_to_sandbox_${entry.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Science,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text("Test Draft in Sandbox", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        } else if (isLatestLesson) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = checkpointPlainHintForModule(lesson.moduleNumber),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }

                            OutlinedTextField(
                                value = checkpointInput,
                                onValueChange = { checkpointInput = it.take(MAX_USER_INPUT_CHARS) },
                                placeholder = {
                                    Text(
                                        "Write your answer or tap 'Fill Starter Example' below...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                minLines = 2,
                                maxLines = 6,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkpoint_submission_input")
                            )

                            MessageTokenCounterBar(
                                text = checkpointInput,
                                contextLimitTokens = MAX_MESSAGE_TOKENS,
                                contextLabel = "Checkpoint answer",
                                tokenCounterTestTag = "checkpoint_message_token_counter",
                                charCounterTestTag = "checkpoint_char_counter"
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        val clean = checkpointInput.trim()
                                        if (clean.isNotEmpty()) {
                                            onSubmitCheckpoint(entry.id, lesson.moduleNumber, clean)
                                            checkpointInput = ""
                                        }
                                    },
                                    enabled = !isGenerating && checkpointInput.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AcademyTheme.colors.llmAccent,
                                        contentColor = AcademyTheme.colors.onLlmAccent
                                    ),
                                    modifier = Modifier.testTag("submit_checkpoint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Submit Checkpoint")
                                }

                                OutlinedButton(
                                    onClick = {
                                        checkpointInput = checkpointStarterTemplateForModule(lesson.moduleNumber)
                                    },
                                    enabled = !isGenerating,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("checkpoint_fill_starter_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Fill Starter Example")
                                }

                                VoiceInputButton(
                                    onSpokenText = { spoken ->
                                        checkpointInput = appendSpokenTranscript(checkpointInput, spoken)
                                    },
                                    enabled = !isGenerating,
                                    testTag = "checkpoint_voice_input_button_${entry.id}"
                                )

                                if (lesson.moduleNumber >= 2 && checkpointInput.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onLoadPromptToSandbox(checkpointInput.trim()) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("draft_to_sandbox_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Science,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Load in Sandbox")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
