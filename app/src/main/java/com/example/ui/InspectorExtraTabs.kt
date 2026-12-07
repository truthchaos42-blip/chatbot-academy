package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatbotEngine
import com.example.data.CurriculumCatalog
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

@Composable
internal fun EvalSuiteTab(
    uiState: AcademyUiState,
    onRunEvals: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InspectorCard(
            title = "Module 7 · 4-Point Stress Test",
            trailing = "Best: ${uiState.config.evalScore}/4"
        ) {
            Text(
                text = "Test your live bot configuration across Happy Path (RAG + Tools), Ambiguity/Memory, Out-of-Scope & Prompt Injection Defense, and Empty-Knowledge Refusal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onRunEvals,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("run_eval_suite_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Run 4-Point Stress Test")
            }

            if (uiState.evalResults.isNotEmpty()) {
                val passed = uiState.evalResults.count { it.passed }
                Text(
                    text = if (passed == 4) {
                        "Perfect 4/4! Your bot passed Happy Path, Memory, Adversarial Defense, and Empty-KB Refusal."
                    } else {
                        "Scored $passed / 4. Follow the failed tips below, adjust settings, and re-run."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (passed == 4) AcademyTheme.colors.toolAccent else AcademyTheme.colors.ruleAccent
                )
            }
        }

        uiState.evalResults.forEach { result ->
            val accent = if (result.passed) AcademyTheme.colors.toolAccent else MaterialTheme.colorScheme.error
            val badgeBg = if (result.passed) AcademyTheme.colors.toolContainer else MaterialTheme.colorScheme.errorContainer
            val badgeFg = if (result.passed) AcademyTheme.colors.onToolContainer else MaterialTheme.colorScheme.onErrorContainer

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (result.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = result.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = if (result.passed) "PASS" else "FAIL",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = result.prompt,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = result.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuizTab(
    uiState: AcademyUiState,
    onSelectAnswer: (Int, Int) -> Unit,
    onRetake: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI Basics Quick Quiz", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${uiState.quizAnsweredCount} of 6 answered · ${uiState.quizCorrectCount} correct",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onRetake,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("retake_quiz_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retake")
            }
        }

        CurriculumCatalog.QUIZ_QUESTIONS.forEach { q ->
            val selectedOpt = uiState.config.quizAnswers.getOrNull(q.index)?.toInt() ?: -1
            val isAnswered = selectedOpt >= 0

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = q.question,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    q.options.forEachIndexed { optIdx, optText ->
                        val isCorrectChoice = optIdx == q.answerIndex
                        val isUserWrong = isAnswered && selectedOpt == optIdx && !isCorrectChoice
                        val isRevealCorrect = isAnswered && isCorrectChoice

                        val bg = when {
                            isRevealCorrect -> AcademyTheme.colors.toolContainer
                            isUserWrong -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val fg = when {
                            isRevealCorrect -> AcademyTheme.colors.onToolContainer
                            isUserWrong -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val border = when {
                            isRevealCorrect -> AcademyTheme.colors.toolAccent
                            isUserWrong -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        val optionStateDesc = when {
                            isRevealCorrect -> "Correct answer"
                            isUserWrong -> "Selected, incorrect"
                            else -> "Unanswered choice"
                        }

                        Surface(
                            onClick = { if (!isAnswered) onSelectAnswer(q.index, optIdx) },
                            enabled = !isAnswered,
                            color = bg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .semantics { stateDescription = optionStateDesc }
                                .testTag("quiz_q${q.index}_opt$optIdx")
                        ) {
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isRevealCorrect) FontWeight.SemiBold else FontWeight.Normal,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (isAnswered) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun CodeAndApiTab(uiState: AcademyUiState) {
    val clipboardManager = LocalClipboardManager.current
    var copiedSnippet by remember { mutableStateOf(false) }
    var copiedPayload by remember { mutableStateOf(false) }

    LaunchedEffect(copiedSnippet) {
        if (copiedSnippet) {
            delay(1800L)
            copiedSnippet = false
        }
    }
    LaunchedEffect(copiedPayload) {
        if (copiedPayload) {
            delay(1800L)
            copiedPayload = false
        }
    }

    val toolsLine = if (uiState.searchGroundingEnabled) {
        ",\n  tools = listOf(Tool.googleSearch())"
    } else {
        ""
    }
    val sampleSnippet = """
// 1. RULE-BASED: fixed keyword lookup
fun getRuleBasedReply(userText: String): String {
  val clean = userText.lowercase()
  for (rule in rules) {
    if (rule.keywords.any { it in clean }) return rule.reply
  }
  return "I only know my keyword list!"
}

// 2. LANGUAGE MODEL: Firebase AI Logic + Streaming Multi-Turn Chat
val model = Firebase.ai.generativeModel(
  modelName = "${uiState.effectiveGeminiModelId}",
  generationConfig = generationConfig {
    temperature = ${ChatbotEngine.formatParam(uiState.config.temperature)}f
    topP = ${ChatbotEngine.formatParam(uiState.config.topP)}f
    frequencyPenalty = ${ChatbotEngine.formatParam(uiState.config.frequencyPenalty)}f
    presencePenalty = ${ChatbotEngine.formatParam(uiState.config.presencePenalty)}f
  },
  systemInstruction = content { text(systemPrompt) }$toolsLine
)
val chat = model.startChat(history = memoryTurns)
chat.sendMessageStream(userMessage).collect { chunk -> ... }
    """.trimIndent()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Both bots share the exact same chat UI. Compare their reply engines:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(sampleSnippet))
                    copiedSnippet = true
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("copy_kotlin_snippet_button")
            ) {
                Icon(
                    imageVector = if (copiedSnippet) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (copiedSnippet) "Copied!" else "Copy Code",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        CodeBlockSurface(code = sampleSnippet, testTag = "code_comparison_block")

        Surface(
            color = AcademyTheme.colors.llmContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AcademyTheme.colors.llmAccent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = AcademyTheme.colors.onLlmContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Security Note: Production apps never hardcode raw LLM API keys in client code. On Android, Firebase AI Logic secures calls via App Check attestation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AcademyTheme.colors.onLlmContainer
                )
            }
        }

        InspectorCard(
            title = "Live API Payload Preview",
            trailing = "Updates live with sliders"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Includes live temperature, top_p, penalties, RAG search config, tools, and active memory turns:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(uiState.liveApiPayloadJson))
                        copiedPayload = true
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("copy_json_payload_button")
                ) {
                    Icon(
                        imageVector = if (copiedPayload) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (copiedPayload) "Copied!" else "Copy JSON",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            CodeBlockSurface(
                code = uiState.liveApiPayloadJson,
                testTag = "live_api_payload_preview"
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CodeBlockSurface(code: String, testTag: String) {
    Surface(
        color = AcademyTheme.colors.codeBackground,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Text(
            text = code,
            fontFamily = MonoFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = AcademyTheme.colors.codeText,
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        )
    }
}
