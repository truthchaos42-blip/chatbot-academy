package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BadgeKind
import com.example.data.BotMode
import com.example.data.ChatEntry
import com.example.data.CurriculumCatalog
import com.example.data.GroundingInfo
import com.example.data.KnowledgeIngestionService
import com.example.data.MAX_USER_INPUT_CHARS
import com.example.data.MessageBadge
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.MonoFontFamily

@Composable
fun ChatPlaygroundScreen(
    uiState: AcademyUiState,
    onSetBotMode: (BotMode) -> Unit,
    onToggleLiveGemini: (Boolean) -> Unit,
    onToggleSearchGrounding: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onSubmitCheckpoint: (String, Int, String) -> Unit,
    onCompareMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenKnowledgeBase: () -> Unit,
    onOpenSandbox: () -> Unit,
    onLoadPromptToSandbox: (String) -> Unit,
    onFetchUrlToKb: (String) -> Unit,
    onIngestFiles: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var showQuickUrlBar by rememberSaveable { mutableStateOf(false) }
    var quickUrlInput by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onIngestFiles(uris)
        }
    }

    val lastEntryLength = (uiState.chatEntries.lastOrNull() as? ChatEntry.Bot)?.text?.length ?: 0
    LaunchedEffect(uiState.chatEntries.size, lastEntryLength) {
        if (uiState.chatEntries.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatEntries.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Mode switch, Live Gemini, Google Search Grounding & Quick URL bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            selected = uiState.botMode == BotMode.RULE,
                            onClick = { onSetBotMode(BotMode.RULE) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AcademyTheme.colors.ruleContainer,
                                activeContentColor = AcademyTheme.colors.onRuleContainer
                            ),
                            modifier = Modifier.testTag("mode_rule_button")
                        ) {
                            Text("1. Rule-Based (If/Then)", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SegmentedButton(
                            selected = uiState.botMode == BotMode.LLM,
                            onClick = { onSetBotMode(BotMode.LLM) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AcademyTheme.colors.llmAccent,
                                activeContentColor = AcademyTheme.colors.onLlmAccent
                            ),
                            modifier = Modifier.testTag("mode_llm_button")
                        ) {
                            Text("2. AI Model (LLM)", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear chat history",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Active bot status line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.botMode == BotMode.RULE) AcademyTheme.colors.ruleAccent
                                else AcademyTheme.colors.llmAccent
                            )
                    )
                    Text(
                        text = if (uiState.botMode == BotMode.RULE) {
                            "Keyword Matcher (${uiState.allRules.size} rules)"
                        } else if (uiState.config.liveGeminiEnabled) {
                            val searchSuffix = if (uiState.searchGroundingEnabled) " + Google Search" else ""
                            "Live Gemini · ${uiState.effectiveGeminiModelId}$searchSuffix"
                        } else {
                            "Instant LLM Simulator · Temp ${uiState.config.temperature}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Horizontally scrollable quick-action chips: Live Gemini, Google Search, + URL to KB, KB (N)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = uiState.config.liveGeminiEnabled,
                        onClick = { onToggleLiveGemini(!uiState.config.liveGeminiEnabled) },
                        label = {
                            Text(
                                text = if (uiState.config.liveGeminiEnabled) "Live Gemini ON" else "Live Gemini",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcademyTheme.colors.llmContainer,
                            selectedLabelColor = AcademyTheme.colors.onLlmContainer,
                            selectedLeadingIconColor = AcademyTheme.colors.llmAccent
                        ),
                        modifier = Modifier.testTag("live_gemini_toggle")
                    )

                    FilterChip(
                        selected = uiState.searchGroundingEnabled,
                        onClick = { onToggleSearchGrounding(!uiState.searchGroundingEnabled) },
                        label = {
                            Text(
                                text = if (uiState.searchGroundingEnabled) "Google Search ON" else "Google Search",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.TravelExplore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcademyTheme.colors.toolContainer,
                            selectedLabelColor = AcademyTheme.colors.onToolContainer,
                            selectedLeadingIconColor = AcademyTheme.colors.toolAccent
                        ),
                        modifier = Modifier.testTag("search_grounding_toggle")
                    )

                    AssistChip(
                        onClick = {
                            documentPicker.launch(KnowledgeIngestionService.SUPPORTED_DOCUMENT_MIME_TYPES)
                        },
                        enabled = !uiState.isIngesting,
                        label = {
                            Text(
                                text = "Upload File",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.testTag("playground_upload_file_button")
                    )

                    FilterChip(
                        selected = showQuickUrlBar,
                        onClick = { showQuickUrlBar = !showQuickUrlBar },
                        label = {
                            Text(
                                text = "Add URL",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AddLink,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("playground_quick_url_toggle")
                    )

                    AssistChip(
                        onClick = onOpenKnowledgeBase,
                        label = {
                            Text(
                                text = "Saved Notes (${uiState.kbSources.count { it.enabled }})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.testTag("playground_open_kb_button")
                    )

                    AssistChip(
                        onClick = onOpenSandbox,
                        label = {
                            Text(
                                text = "Test Your Bot",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = null,
                                tint = AcademyTheme.colors.toolAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = AcademyTheme.colors.toolContainer,
                            labelColor = AcademyTheme.colors.onToolContainer
                        ),
                        modifier = Modifier.testTag("playground_open_sandbox_button")
                    )
                }

                // Live file/URL ingestion progress indicator
                AnimatedVisibility(visible = uiState.isIngesting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = AcademyTheme.colors.llmAccent
                        )
                        Text(
                            text = uiState.ingestingStatus ?: "Processing knowledge source...",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcademyTheme.colors.llmAccent
                        )
                    }
                }

                // Inline Quick URL Fetch & Ingest Bar
                AnimatedVisibility(visible = showQuickUrlBar) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = quickUrlInput,
                                onValueChange = { quickUrlInput = it },
                                placeholder = {
                                    Text(
                                        "https://example.com (fetch to Knowledge Base)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = AcademyTheme.colors.llmAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (!uiState.isIngesting && quickUrlInput.isNotBlank()) {
                                            onFetchUrlToKb(quickUrlInput)
                                            quickUrlInput = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playground_url_input")
                            )
                            Button(
                                onClick = {
                                    onFetchUrlToKb(quickUrlInput)
                                    quickUrlInput = ""
                                },
                                enabled = !uiState.isIngesting && quickUrlInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("playground_fetch_url_button")
                            ) {
                                if (uiState.isIngesting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Fetch", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick prompt chips
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TRY:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    (CurriculumCatalog.BASIC_PROMPTS + CurriculumCatalog.LAB_PROMPTS).forEach { prompt ->
                        AssistChip(
                            onClick = { onSendMessage(prompt) },
                            label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.testTag("prompt_chip_${prompt.take(12)}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // Chat message stream
        val latestStructuredId = uiState.chatEntries
            .lastOrNull { it is ChatEntry.StructuredLesson }
            ?.id

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.chatEntries, key = { it.id }) { entry ->
                when (entry) {
                    is ChatEntry.User -> UserBubble(entry.text)
                    is ChatEntry.Bot -> BotBubble(
                        entry = entry,
                        isIngesting = uiState.isIngesting,
                        onAddSourceUrlToKb = onFetchUrlToKb
                    )
                    is ChatEntry.StructuredLesson -> StructuredLessonCard(
                        entry = entry,
                        isLatestLesson = entry.id == latestStructuredId,
                        isGenerating = uiState.isGenerating,
                        onSubmitCheckpoint = onSubmitCheckpoint,
                        onLoadPromptToSandbox = onLoadPromptToSandbox
                    )
                    is ChatEntry.Compare -> CompareBubble(entry)
                }
            }

            if (uiState.chatEntries.size == 1 && !uiState.isGenerating) {
                item(key = "beginner_welcome_cta") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AcademyTheme.colors.llmContainer,
                        border = BorderStroke(1.dp, AcademyTheme.colors.llmAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ready for your first 1-minute AI lesson?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.onLlmContainer
                            )
                            Text(
                                text = "Tap below to open Lesson 1—your AI Tutor will walk you through one simple idea at a time with fill-in-the-blank examples.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AcademyTheme.colors.onLlmContainer
                            )
                            Button(
                                onClick = { onSendMessage("Start Module 1") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AcademyTheme.colors.llmAccent,
                                    contentColor = AcademyTheme.colors.onLlmAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("playground_welcome_start_m1_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Lesson 1: Rule-Based vs. AI")
                            }
                        }
                    }
                }
            }

            val hasStreamingBubble = uiState.chatEntries.any { it is ChatEntry.Bot && it.isStreaming }
            if (uiState.isGenerating && !hasStreamingBubble) {
                item(key = "generating_indicator") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (uiState.config.liveGeminiEnabled) {
                                if (uiState.searchGroundingEnabled) "Searching Google & generating..." else "Calling live Gemini..."
                            } else {
                                "Thinking..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Input area with Voice, Compare, Send & live visual Message Token Counter (~4 chars/token)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it.take(MAX_USER_INPUT_CHARS) },
                        placeholder = {
                            Text(
                                if (uiState.searchGroundingEnabled) {
                                    "Ask anything with live Google Search grounding..."
                                } else {
                                    "Ask 'Start Module 1', submit a checkpoint, or test RAG/tools..."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank()) {
                                    onSendMessage(inputText)
                                    inputText = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field")
                    )

                    VoiceInputButton(
                        onSpokenText = { spoken ->
                            inputText = appendSpokenTranscript(inputText, spoken)
                        },
                        enabled = !uiState.isGenerating,
                        testTag = "chat_voice_input_button"
                    )

                    FilledTonalIconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                onCompareMessage(inputText)
                                inputText = ""
                            }
                        },
                        enabled = !uiState.isGenerating && inputText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("compare_bots_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Balance,
                            contentDescription = "Compare Rule-Based and LLM side by side"
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        },
                        enabled = !uiState.isGenerating && inputText.isNotBlank(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message"
                        )
                    }
                }
                MessageTokenCounterBar(
                    text = inputText,
                    activeContextTokens = uiState.memoryWindow.usedTokens,
                    contextLimitTokens = CurriculumCatalog.CONTEXT_LIMIT_TOKENS,
                    contextLabel = "Memory window",
                    tokenCounterTestTag = "playground_message_token_counter",
                    charCounterTestTag = "playground_char_counter",
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BotBubble(
    entry: ChatEntry.Bot,
    isIngesting: Boolean,
    onAddSourceUrlToKb: (String) -> Unit
) {
    val accent = if (entry.mode == BotMode.RULE) AcademyTheme.colors.ruleAccent else AcademyTheme.colors.llmAccent
    val modeName = if (entry.mode == BotMode.RULE) "Rule-Based" else "LLM"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (entry.mode == BotMode.RULE) Icons.Rounded.SmartToy else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = modeName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    if (entry.isStreaming) {
                        Spacer(Modifier.width(4.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = accent
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (entry.text.isEmpty() && entry.isStreaming) "Thinking..." else entry.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (entry.text.isEmpty() && entry.isStreaming) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                val grounding = entry.grounding
                if (grounding != null && grounding.isNotEmpty) {
                    Spacer(Modifier.height(10.dp))
                    GroundingSourcesSection(
                        grounding = grounding,
                        isIngesting = isIngesting,
                        onAddSourceUrlToKb = onAddSourceUrlToKb
                    )
                }
            }
        }

        if (entry.badges.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                entry.badges.forEach { badge ->
                    BadgePill(badge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroundingSourcesSection(
    grounding: GroundingInfo,
    isIngesting: Boolean,
    onAddSourceUrlToKb: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AcademyTheme.colors.toolAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = AcademyTheme.colors.toolAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Grounded with Google Search",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AcademyTheme.colors.onToolContainer
                )
            }

            if (grounding.searchQueries.isNotEmpty()) {
                Text(
                    text = "Queries: ${grounding.searchQueries.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (grounding.sources.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    grounding.sources.take(4).forEachIndexed { idx, src ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = {
                                    runCatching { uriHandler.openUri(src.uri) }
                                },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("grounding_source_link_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open web source",
                                        tint = AcademyTheme.colors.llmAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = src.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onAddSourceUrlToKb(src.uri) },
                                enabled = !isIngesting,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("grounding_add_kb_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryAdd,
                                    contentDescription = "Fetch and add source to Knowledge Base",
                                    tint = AcademyTheme.colors.toolAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompareBubble(entry: ChatEntry.Compare) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "SIDE-BY-SIDE COMPARISON",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Rule-Based side
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, AcademyTheme.colors.ruleAccent.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "1. RULE-BASED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AcademyTheme.colors.ruleAccent
                    )
                    Text(
                        text = entry.ruleReply.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        entry.ruleReply.badges.forEach { BadgePill(it) }
                    }
                }
            }

            // LLM side
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, AcademyTheme.colors.llmAccent.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "2. LLM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.colors.llmAccent
                        )
                        Text(
                            text = entry.temperatureLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = entry.llmReply.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        entry.llmReply.badges.forEach { BadgePill(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(badge: MessageBadge) {
    val (bg, fg) = when (badge.kind) {
        BadgeKind.TOOL -> AcademyTheme.colors.toolContainer to AcademyTheme.colors.onToolContainer
        BadgeKind.KB -> AcademyTheme.colors.llmContainer to AcademyTheme.colors.onLlmContainer
        BadgeKind.WARN -> AcademyTheme.colors.ruleContainer to AcademyTheme.colors.onRuleContainer
        BadgeKind.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = badge.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
