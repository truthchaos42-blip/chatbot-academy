package com.example.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatbotEngine
import com.example.data.CurriculumCatalog
import com.example.data.GeminiModelOption
import com.example.data.KnowledgeSourceDoc
import com.example.data.SearchMethod
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectorScreen(
    uiState: AcademyUiState,
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectTab: (InspectorTab) -> Unit,
    onUpdateSystemPrompt: (String) -> Unit,
    onApplyAcademyInstructor: () -> Unit,
    onCyclePersona: () -> Unit,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onUpdateTemperature: (Double) -> Unit,
    onUpdateTopP: (Double) -> Unit,
    onUpdateFrequencyPenalty: (Double) -> Unit,
    onUpdatePresencePenalty: (Double) -> Unit,
    onResetSamplingDefaults: () -> Unit = {},
    onSetSearchMethod: (SearchMethod) -> Unit,
    onUpdateKbNotes: (String) -> Unit,
    onCycleSampleNotes: () -> Unit,
    onIngestFiles: (List<Uri>, Boolean) -> Unit,
    onAppendSourceToNotes: (KnowledgeSourceDoc) -> Unit,
    onScrapeUrl: (String, Boolean) -> Unit,
    onRescrapeUrlSource: (KnowledgeSourceDoc) -> Unit,
    onToggleKbSource: (String, Boolean) -> Unit,
    onDeleteKbSource: (String) -> Unit,
    onSetSearchGroundingEnabled: (Boolean) -> Unit,
    onSetCalcEnabled: (Boolean) -> Unit,
    onSetClockEnabled: (Boolean) -> Unit,
    onAddCustomRule: (String, String) -> Unit,
    onDeleteCustomRule: (String) -> Unit,
    onRunEvals: () -> Unit,
    onSelectQuizAnswer: (Int, Int) -> Unit,
    onRetakeQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = InspectorTab.entries
    val selectedIdx = tabs.indexOf(uiState.activeInspectorTab).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedIdx,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { idx, tab ->
                Tab(
                    selected = idx == selectedIdx,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("inspector_tab_${tab.name.lowercase()}")
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (uiState.activeInspectorTab) {
            InspectorTab.HOOD -> UnderTheHoodTab(
                uiState = uiState,
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                onUpdateSystemPrompt = onUpdateSystemPrompt,
                onApplyAcademyInstructor = onApplyAcademyInstructor,
                onCyclePersona = onCyclePersona,
                onSelectGeminiModel = onSelectGeminiModel,
                onUpdateTemperature = onUpdateTemperature,
                onUpdateTopP = onUpdateTopP,
                onUpdateFrequencyPenalty = onUpdateFrequencyPenalty,
                onUpdatePresencePenalty = onUpdatePresencePenalty,
                onResetSamplingDefaults = onResetSamplingDefaults,
                onSetSearchMethod = onSetSearchMethod,
                onUpdateKbNotes = onUpdateKbNotes,
                onCycleSampleNotes = onCycleSampleNotes,
                onIngestFiles = onIngestFiles,
                onScrapeUrl = { url -> onScrapeUrl(url, false) },
                onToggleKbSource = onToggleKbSource,
                onDeleteKbSource = onDeleteKbSource,
                onSetSearchGroundingEnabled = onSetSearchGroundingEnabled,
                onSetCalcEnabled = onSetCalcEnabled,
                onSetClockEnabled = onSetClockEnabled,
                onAddCustomRule = onAddCustomRule,
                onDeleteCustomRule = onDeleteCustomRule
            )
            InspectorTab.KNOWLEDGE -> KnowledgeBaseTab(
                uiState = uiState,
                onSetSearchMethod = onSetSearchMethod,
                onUpdateKbNotes = onUpdateKbNotes,
                onCycleSampleNotes = onCycleSampleNotes,
                onIngestFiles = onIngestFiles,
                onAppendSourceToNotes = onAppendSourceToNotes,
                onScrapeUrl = onScrapeUrl,
                onRescrapeUrlSource = onRescrapeUrlSource,
                onToggleKbSource = onToggleKbSource,
                onDeleteKbSource = onDeleteKbSource
            )
            InspectorTab.EVALS -> EvalSuiteTab(
                uiState = uiState,
                onRunEvals = onRunEvals
            )
            InspectorTab.QUIZ -> QuizTab(
                uiState = uiState,
                onSelectAnswer = onSelectQuizAnswer,
                onRetake = onRetakeQuiz
            )
            InspectorTab.CODE -> CodeAndApiTab(
                uiState = uiState
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnderTheHoodTab(
    uiState: AcademyUiState,
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdateSystemPrompt: (String) -> Unit,
    onApplyAcademyInstructor: () -> Unit,
    onCyclePersona: () -> Unit,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onUpdateTemperature: (Double) -> Unit,
    onUpdateTopP: (Double) -> Unit,
    onUpdateFrequencyPenalty: (Double) -> Unit,
    onUpdatePresencePenalty: (Double) -> Unit,
    onResetSamplingDefaults: () -> Unit,
    onSetSearchMethod: (SearchMethod) -> Unit,
    onUpdateKbNotes: (String) -> Unit,
    onCycleSampleNotes: () -> Unit,
    onIngestFiles: (List<Uri>, Boolean) -> Unit,
    onScrapeUrl: (String) -> Unit,
    onToggleKbSource: (String, Boolean) -> Unit,
    onDeleteKbSource: (String) -> Unit,
    onSetSearchGroundingEnabled: (Boolean) -> Unit,
    onSetCalcEnabled: (Boolean) -> Unit,
    onSetClockEnabled: (Boolean) -> Unit,
    onAddCustomRule: (String, String) -> Unit,
    onDeleteCustomRule: (String) -> Unit
) {
    var urlInput by rememberSaveable { mutableStateOf("") }
    var newRuleKeyword by rememberSaveable { mutableStateOf("") }
    var newRuleReply by rememberSaveable { mutableStateOf("") }
    var showOptionalSliders by rememberSaveable { mutableStateOf(false) }

    val mem = uiState.memoryWindow
    val memPct = (mem.usedTokens.toFloat() / CurriculumCatalog.CONTEXT_LIMIT_TOKENS.toFloat()).coerceIn(0f, 1f)
    val memColor = when {
        memPct > 0.85f -> MaterialTheme.colorScheme.error
        memPct > 0.60f -> AcademyTheme.colors.ruleAccent
        else -> AcademyTheme.colors.toolAccent
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Personalize Appearance Theme (Light / Dark / Cyberpunk)
        InspectorCard(
            title = "Appearance Theme",
            trailing = themeMode.label
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AppThemeMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size),
                        icon = {
                            Icon(
                                imageVector = when (mode) {
                                    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                    AppThemeMode.CYBERPUNK -> Icons.Rounded.ElectricBolt
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("inspector_theme_${mode.wireValue}")
                    ) {
                        Text(mode.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }

        // 1. Memory Bucket
        InspectorCard(
            title = "1. Memory Bucket (Context Limit)",
            trailing = "${mem.usedTokens} / ${CurriculumCatalog.CONTEXT_LIMIT_TOKENS} tokens"
        ) {
            LinearProgressIndicator(
                progress = { memPct },
                color = memColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Text(
                text = if (mem.droppedCount > 0) {
                    "${mem.droppedCount} older message(s) dropped to stay inside the ${CurriculumCatalog.CONTEXT_LIMIT_TOKENS}-token bucket!"
                } else {
                    "As you chat, older messages drop out once the bucket hits ${CurriculumCatalog.CONTEXT_LIMIT_TOKENS} tokens."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (mem.droppedCount > 0) AcademyTheme.colors.ruleAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 2. System Instruction & LLM Generation Parameters (temperature, top_p, frequency_penalty, presence_penalty)
        InspectorCard(
            title = "2. System Prompt & LLM Parameters",
            trailing = CurriculumCatalog.PERSONAS[uiState.config.personaIndex.coerceIn(0, CurriculumCatalog.PERSONAS.lastIndex)].name
        ) {
            OutlinedTextField(
                value = uiState.config.systemPrompt,
                onValueChange = onUpdateSystemPrompt,
                label = { Text("System Instruction (4-Block Contract)") },
                supportingText = {
                    val badge = if (ChatbotEngine.isAcademyInstructorPrompt(uiState.config.systemPrompt)) {
                        "Academy Instructor active · ${uiState.config.systemPrompt.length} / 6000 chars"
                    } else {
                        "${uiState.config.systemPrompt.length} / 6000 chars"
                    }
                    Text(badge, style = MaterialTheme.typography.labelSmall)
                },
                minLines = 3,
                maxLines = 8,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("system_prompt_input")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = onApplyAcademyInstructor,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("apply_instructor_prompt_button")
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Academy Instructor")
                }
                OutlinedButton(
                    onClick = onCyclePersona,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("cycle_persona_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Try another persona")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Live Gemini Model Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Gemini Model", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = uiState.effectiveGeminiModelId,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = AcademyTheme.colors.llmAccent
                    )
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    GeminiModelOption.entries.forEachIndexed { idx, option ->
                        SegmentedButton(
                            selected = uiState.selectedGeminiModel == option,
                            onClick = { onSelectGeminiModel(option) },
                            shape = SegmentedButtonDefaults.itemShape(idx, GeminiModelOption.entries.size),
                            modifier = Modifier.testTag("gemini_model_${option.name.lowercase()}")
                        ) {
                            Text(option.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                Text(
                    text = if (uiState.searchGroundingEnabled) {
                        "Google Search Grounding uses gemini-3.8-flash automatically for real-time web results."
                    } else {
                        uiState.selectedGeminiModel.subtitle
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Temperature (0.0 .. 1.0) — Primary Beginner Knob
            val tempModeWord = when {
                uiState.config.temperature <= 0.25 -> "Strict & Factual"
                uiState.config.temperature >= 0.75 -> "Wild & Creative"
                else -> "Balanced"
            }
            ParameterSliderRow(
                label = "Temperature (Creativity Dial)",
                codeKey = "temperature",
                plainHint = "Low (0.0–0.3) sticks strictly to facts. High (0.8–1.0) brainstorms playfully, but may make things up.",
                valueText = "${ChatbotEngine.formatParam(uiState.config.temperature)} · $tempModeWord",
                a11yStateDescription = "${ChatbotEngine.formatParam(uiState.config.temperature)}, $tempModeWord",
                value = uiState.config.temperature.toFloat(),
                range = 0f..1f,
                steps = 9,
                leftCaption = "0.0 Strict",
                rightCaption = "1.0 Creative",
                testTag = "temperature_slider",
                onValueChange = { onUpdateTemperature(it.toDouble()) }
            )

            // Collapsible Optional Advanced Knobs + One-Tap Safe Defaults Reset
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { showOptionalSliders = !showOptionalSliders },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("toggle_advanced_sampling_button")
                ) {
                    Icon(
                        imageVector = if (showOptionalSliders) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (showOptionalSliders) "Hide Extra Sliders" else "More Sliders (Optional)",
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                OutlinedButton(
                    onClick = onResetSamplingDefaults,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("reset_sampling_defaults_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Reset Safe Defaults",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            AnimatedVisibility(visible = showOptionalSliders) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Top-P (0.0 .. 1.0)
                    ParameterSliderRow(
                        label = "Top-P (Word Choice Pool)",
                        codeKey = "top_p",
                        plainHint = "Controls how many candidate words the AI considers at once (0.9 is a great everyday default).",
                        valueText = ChatbotEngine.formatParam(uiState.config.topP),
                        a11yStateDescription = "Top P ${ChatbotEngine.formatParam(uiState.config.topP)}",
                        value = uiState.config.topP.toFloat(),
                        range = 0f..1f,
                        steps = 19,
                        leftCaption = "0.0 Narrow",
                        rightCaption = "1.0 Wide Pool",
                        testTag = "top_p_slider",
                        onValueChange = { onUpdateTopP(it.toDouble()) }
                    )

                    // Frequency Penalty (-2.0 .. 2.0)
                    ParameterSliderRow(
                        label = "Frequency Penalty (Stop Repeating Words)",
                        codeKey = "frequency_penalty",
                        plainHint = "Positive values discourage repeating the exact same words over and over.",
                        valueText = ChatbotEngine.formatParam(uiState.config.frequencyPenalty),
                        a11yStateDescription = "Frequency penalty ${ChatbotEngine.formatParam(uiState.config.frequencyPenalty)}",
                        value = uiState.config.frequencyPenalty.toFloat(),
                        range = -2f..2f,
                        steps = 39,
                        leftCaption = "-2.0 Repeat OK",
                        rightCaption = "+2.0 Less Repeat",
                        testTag = "frequency_penalty_slider",
                        onValueChange = { onUpdateFrequencyPenalty(it.toDouble()) }
                    )

                    // Presence Penalty (-2.0 .. 2.0)
                    ParameterSliderRow(
                        label = "Presence Penalty (Bring Up New Ideas)",
                        codeKey = "presence_penalty",
                        plainHint = "Positive values nudge the bot to explore fresh sub-topics instead of staying on one point.",
                        valueText = ChatbotEngine.formatParam(uiState.config.presencePenalty),
                        a11yStateDescription = "Presence penalty ${ChatbotEngine.formatParam(uiState.config.presencePenalty)}",
                        value = uiState.config.presencePenalty.toFloat(),
                        range = -2f..2f,
                        steps = 39,
                        leftCaption = "-2.0 Stay on Topic",
                        rightCaption = "+2.0 Fresh Topics",
                        testTag = "presence_penalty_slider",
                        onValueChange = { onUpdatePresencePenalty(it.toDouble()) }
                    )
                }
            }
        }

        // 3. Knowledge Base (RAG): Exact vs Embeddings + File Upload (TXT, PDF, DOCX) + URL Scraper + Editable Notes
        InspectorCard(
            title = "3. Knowledge Base (RAG Sources)",
            trailing = "${uiState.kbSources.count { it.enabled }} active source(s)"
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.searchMethod == SearchMethod.EXACT,
                    onClick = { onSetSearchMethod(SearchMethod.EXACT) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("search_exact_button")
                ) {
                    Text("Exact Words", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = uiState.searchMethod == SearchMethod.EMBEDDINGS,
                    onClick = { onSetSearchMethod(SearchMethod.EMBEDDINGS) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("search_embeddings_button")
                ) {
                    Text("Meaning (Embeddings)", style = MaterialTheme.typography.labelSmall)
                }
            }

            Text(
                text = "Synonyms: internet≈wifi, code≈password, open≈hours, coffee≈latte, boss≈supervisor",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Reusable File Picker component (TXT, PDF, DOCX -> extract & append to Knowledge Base Notes)
            KnowledgeFilePickerCard(
                isProcessing = uiState.isIngesting,
                processingStatus = uiState.ingestingStatus,
                lastImportSummary = uiState.lastFileImportSummary,
                onFilesSelected = onIngestFiles,
                compact = true,
                buttonTestTag = "upload_kb_file_button"
            )

            // URL Scraping row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://example.com/docs", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scrape_url_input")
                )
                Button(
                    onClick = {
                        onScrapeUrl(urlInput)
                        urlInput = ""
                    },
                    enabled = !uiState.isIngesting && urlInput.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("scrape_url_button")
                ) {
                    if (uiState.isIngesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Ingest")
                    }
                }
            }

            // List of ingested files & scraped URLs
            if (uiState.kbSources.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.kbSources.forEach { src ->
                        KbSourceRow(
                            source = src,
                            onToggle = { onToggleKbSource(src.id, it) },
                            onDelete = { onDeleteKbSource(src.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Editable Manual Notes + Sample Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Notes (${CurriculumCatalog.SAMPLE_NOTES[uiState.config.notesPresetIndex.coerceIn(0, CurriculumCatalog.SAMPLE_NOTES.lastIndex)].label})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedButton(
                    onClick = onCycleSampleNotes,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("switch_notes_preset_button")
                ) {
                    Text("Switch sample", style = MaterialTheme.typography.labelSmall)
                }
            }

            OutlinedTextField(
                value = uiState.config.kbNotes,
                onValueChange = onUpdateKbNotes,
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kb_notes_input")
            )
        }

        // 4. Bot Tools
        InspectorCard(
            title = "4. Bot Tools (Actions)",
            trailing = "Give the bot hands"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.TravelExplore, contentDescription = null, tint = AcademyTheme.colors.toolAccent)
                    Column {
                        Text("Google Search Grounding", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Live web data & cited sources via Firebase AI Logic",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = uiState.searchGroundingEnabled,
                    onCheckedChange = onSetSearchGroundingEnabled,
                    modifier = Modifier.testTag("tool_search_grounding_switch")
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = AcademyTheme.colors.toolAccent)
                    Column {
                        Text("Calculator", style = MaterialTheme.typography.titleSmall)
                        Text("Exact arithmetic (e.g. 24 * 7, 15% of 80)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = uiState.config.calcToolEnabled,
                    onCheckedChange = onSetCalcEnabled,
                    modifier = Modifier.testTag("tool_calc_switch")
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = AcademyTheme.colors.toolAccent)
                    Column {
                        Text("Live Clock", style = MaterialTheme.typography.titleSmall)
                        Text("Real-time date & clock lookup", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = uiState.config.clockToolEnabled,
                    onCheckedChange = onSetClockEnabled,
                    modifier = Modifier.testTag("tool_clock_switch")
                )
            }
        }

        // 5. Token Visualizer
        InspectorCard(
            title = "Token Visualizer",
            trailing = "${uiState.lastTokenChunks.size} chunks"
        ) {
            if (uiState.lastTokenChunks.isEmpty()) {
                Text(
                    text = "Send a message in the Playground to see how it is sliced into token chunks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val palette = AcademyTheme.colors.tokenPalette
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    uiState.lastTokenChunks.forEachIndexed { idx, chunk ->
                        val (bg, fg) = palette[idx % palette.size]
                        Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = chunk,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Last Turn Diagnostic
        InspectorCard(
            title = "Last Turn Diagnostic",
            trailing = "${mem.kept.size} msgs in memory"
        ) {
            Text(
                text = uiState.lastDiagnostic,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 7. Rule-Based Keyword List + Custom Rule Builder
        InspectorCard(
            title = "Rule-Based Keyword List",
            trailing = "${uiState.allRules.size} rules"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = newRuleKeyword,
                    onValueChange = { newRuleKeyword = it },
                    placeholder = { Text("Keyword (e.g. price)", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("new_rule_keyword_input")
                )
                OutlinedTextField(
                    value = newRuleReply,
                    onValueChange = { newRuleReply = it },
                    placeholder = { Text("Bot reply...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("new_rule_reply_input")
                )
            }
            FilledTonalButton(
                onClick = {
                    onAddCustomRule(newRuleKeyword, newRuleReply)
                    newRuleKeyword = ""
                    newRuleReply = ""
                },
                enabled = newRuleKeyword.isNotBlank() && newRuleReply.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_custom_rule_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Custom Keyword Rule")
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                uiState.allRules.forEach { rule ->
                    val matched = rule.id == uiState.lastMatchedRuleId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (matched) AcademyTheme.colors.ruleContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (matched) AcademyTheme.colors.ruleAccent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.keywords.joinToString(", "),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AcademyTheme.colors.onRuleContainer
                                )
                                Text(
                                    text = rule.reply,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!rule.isBuiltIn) {
                                IconButton(
                                    onClick = { onDeleteCustomRule(rule.id) },
                                    modifier = Modifier.testTag("delete_rule_${rule.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete custom rule",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ParameterSliderRow(
    label: String,
    codeKey: String,
    plainHint: String,
    valueText: String,
    a11yStateDescription: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    leftCaption: String,
    rightCaption: String,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = codeKey,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = AcademyTheme.colors.llmContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = valueText,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = AcademyTheme.colors.onLlmContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
        Text(
            text = plainHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = a11yStateDescription }
                .testTag(testTag)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(leftCaption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(rightCaption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun KbSourceRow(
    source: KnowledgeSourceDoc,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (source.sourceType == "URL") Icons.Rounded.Language else Icons.Rounded.Description,
                contentDescription = null,
                tint = AcademyTheme.colors.llmAccent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = AcademyTheme.colors.llmContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = source.sourceType,
                            style = MaterialTheme.typography.labelSmall,
                            color = AcademyTheme.colors.onLlmContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = source.title,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${source.lineCount} indexed lines",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = source.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("toggle_source_${source.id}")
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_source_${source.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove knowledge source",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
internal fun InspectorCard(
    title: String,
    trailing: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}
