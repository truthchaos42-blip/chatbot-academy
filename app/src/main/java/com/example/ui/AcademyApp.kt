package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.firebase.signOutUser
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.NightSurfaceVariant

private enum class ExpandedViewMode(val label: String) {
    SPLIT("Split"),
    GUIDE("Guide"),
    LAB("Lab")
}

@Composable
fun AcademyApp(
    viewModel: AcademyViewModel,
    userEmail: String?,
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onLocalSignOut: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var expandedViewMode by rememberSaveable { mutableStateOf(ExpandedViewMode.SPLIT) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var showJargonGlossary by rememberSaveable { mutableStateOf(false) }

    if (showResetConfirm) {
        ResetProgressConfirmDialog(
            onConfirm = {
                showResetConfirm = false
                viewModel.resetAllProgress()
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showJargonGlossary) {
        AiJargonGlossaryDialog(
            onDismiss = { showJargonGlossary = false }
        )
    }

    // Support system Back navigation cleanly between top-level sections on compact screens
    BackHandler(enabled = uiState.activeSection != AppSection.GUIDE) {
        viewModel.selectSection(AppSection.GUIDE)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                AcademyTopHeader(
                    uiState = uiState,
                    isExpanded = isExpanded,
                    expandedViewMode = expandedViewMode,
                    onExpandedViewModeChange = { expandedViewMode = it },
                    onToggleSandboxPanel = viewModel::toggleSandboxPanel,
                    onOpenGlossary = { showJargonGlossary = true },
                    themeMode = themeMode,
                    onSelectThemeMode = onSelectThemeMode,
                    userEmail = userEmail,
                    onSignOut = {
                        onLocalSignOut()
                        signOutUser(credentialManager, scope)
                    }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = uiState.activeSection == AppSection.GUIDE,
                            onClick = { viewModel.selectSection(AppSection.GUIDE) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeSection == AppSection.GUIDE) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook,
                                    contentDescription = "Guide"
                                )
                            },
                            label = { Text("Guide", maxLines = 1) },
                            modifier = Modifier.testTag("nav_guide")
                        )
                        NavigationBarItem(
                            selected = uiState.activeSection == AppSection.PLAYGROUND,
                            onClick = { viewModel.selectSection(AppSection.PLAYGROUND) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeSection == AppSection.PLAYGROUND) Icons.AutoMirrored.Rounded.Chat else Icons.Outlined.Forum,
                                    contentDescription = "Playground"
                                )
                            },
                            label = { Text("Tutor", maxLines = 1) },
                            modifier = Modifier.testTag("nav_playground")
                        )
                        NavigationBarItem(
                            selected = uiState.activeSection == AppSection.SANDBOX,
                            onClick = { viewModel.selectSection(AppSection.SANDBOX) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeSection == AppSection.SANDBOX) Icons.Rounded.Science else Icons.Outlined.Science,
                                    contentDescription = "Test Your Bot"
                                )
                            },
                            label = { Text("Test Bot", maxLines = 1) },
                            modifier = Modifier.testTag("nav_sandbox")
                        )
                        NavigationBarItem(
                            selected = uiState.activeSection == AppSection.INSPECTOR,
                            onClick = { viewModel.selectSection(AppSection.INSPECTOR) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeSection == AppSection.INSPECTOR) Icons.Rounded.Tune else Icons.Outlined.Tune,
                                    contentDescription = "Inspector"
                                )
                            },
                            label = { Text("Inspector", maxLines = 1) },
                            modifier = Modifier.testTag("nav_inspector")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Status or Error feedback banner
                val bannerText = uiState.errorMessage ?: uiState.statusBanner
                val isError = uiState.errorMessage != null
                AnimatedVisibility(visible = bannerText != null) {
                    if (bannerText != null) {
                        Surface(
                            color = if (isError) MaterialTheme.colorScheme.errorContainer else AcademyTheme.colors.toolContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = bannerText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else AcademyTheme.colors.onToolContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = viewModel::dismissBanner,
                                    modifier = Modifier.testTag("dismiss_banner_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss notification",
                                        tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else AcademyTheme.colors.onToolContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isExpanded) {
                    // Canonical Multi-Pane Layout on Tablets / Foldables with Left Module 1-7 Stepper & Toggleable Right-Side Bot Sandbox
                    Row(modifier = Modifier.fillMaxSize()) {
                        ModuleStepperSidebar(
                            uiState = uiState,
                            onSelectModule = viewModel::selectStepperModule,
                            onToggleJumpOverride = viewModel::toggleJumpOverride,
                            onRequestResetProgress = { showResetConfirm = true }
                        )
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (expandedViewMode == ExpandedViewMode.SPLIT || expandedViewMode == ExpandedViewMode.GUIDE) {
                            GuideScreen(
                                uiState = uiState,
                                onSelectModule = viewModel::selectModule,
                                onRunExperiment = viewModel::runModuleExperiment,
                                onStartInteractiveModule = viewModel::startInteractiveModule,
                                onOpenGlossary = { showJargonGlossary = true },
                                modifier = Modifier
                                    .weight(if (expandedViewMode == ExpandedViewMode.GUIDE) 1f else 0.9f)
                                    .fillMaxHeight()
                            )
                        }
                        if (expandedViewMode == ExpandedViewMode.SPLIT) {
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        if (expandedViewMode == ExpandedViewMode.SPLIT || expandedViewMode == ExpandedViewMode.LAB) {
                            ChatPlaygroundScreen(
                                uiState = uiState,
                                onSetBotMode = viewModel::setBotMode,
                                onToggleLiveGemini = viewModel::toggleLiveGemini,
                                onToggleSearchGrounding = viewModel::setSearchGroundingEnabled,
                                onSendMessage = viewModel::sendMessage,
                                onSubmitCheckpoint = viewModel::submitCheckpoint,
                                onCompareMessage = viewModel::runCompare,
                                onClearChat = viewModel::clearChat,
                                onOpenKnowledgeBase = viewModel::openKnowledgeBaseTab,
                                onOpenSandbox = viewModel::toggleSandboxPanel,
                                onLoadPromptToSandbox = viewModel::loadPromptIntoSandbox,
                                onFetchUrlToKb = { url -> viewModel.fetchAndAddUrlToKnowledgeBase(url, false) },
                                onIngestFiles = { uris -> viewModel.ingestFiles(uris, appendToNotes = true) },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight()
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            if (uiState.showSandboxPanel) {
                                BotSandboxScreen(
                                    uiState = uiState,
                                    onUpdateSandboxPrompt = viewModel::updateSandboxPrompt,
                                    onLoadDraftFromAcademy = viewModel::loadLatestDraftIntoSandbox,
                                    onUpdateSandboxTemperature = viewModel::updateSandboxTemperature,
                                    onSendSandboxMessage = viewModel::sendSandboxMessage,
                                    onClearSandboxChat = viewModel::clearSandboxChat,
                                    onApplyToMainBot = viewModel::applySandboxToMainBot,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            } else {
                                InspectorScreen(
                                    uiState = uiState,
                                    themeMode = themeMode,
                                    onSelectThemeMode = onSelectThemeMode,
                                    onSelectTab = viewModel::selectInspectorTab,
                                    onUpdateSystemPrompt = viewModel::updateSystemPrompt,
                                    onApplyAcademyInstructor = viewModel::applyAcademyInstructorPreset,
                                    onCyclePersona = viewModel::cyclePersona,
                                    onSelectGeminiModel = viewModel::selectGeminiModel,
                                    onUpdateTemperature = viewModel::updateTemperature,
                                    onUpdateTopP = viewModel::updateTopP,
                                    onUpdateFrequencyPenalty = viewModel::updateFrequencyPenalty,
                                    onUpdatePresencePenalty = viewModel::updatePresencePenalty,
                                    onResetSamplingDefaults = viewModel::resetSamplingToDefaults,
                                    onSetSearchMethod = viewModel::setSearchMethod,
                                    onUpdateKbNotes = viewModel::updateKbNotes,
                                    onCycleSampleNotes = viewModel::cycleSampleNotes,
                                    onIngestFiles = viewModel::ingestFiles,
                                    onAppendSourceToNotes = viewModel::appendSourceToNotes,
                                    onScrapeUrl = viewModel::scrapeUrl,
                                    onRescrapeUrlSource = viewModel::rescrapeUrlSource,
                                    onToggleKbSource = viewModel::toggleKbSource,
                                    onDeleteKbSource = viewModel::deleteKbSource,
                                    onSetSearchGroundingEnabled = viewModel::setSearchGroundingEnabled,
                                    onSetCalcEnabled = viewModel::setCalcToolEnabled,
                                    onSetClockEnabled = viewModel::setClockToolEnabled,
                                    onAddCustomRule = viewModel::addCustomRule,
                                    onDeleteCustomRule = viewModel::deleteCustomRule,
                                    onRunEvals = viewModel::runEvalSuite,
                                    onSelectQuizAnswer = viewModel::selectQuizAnswer,
                                    onRetakeQuiz = viewModel::retakeQuiz,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                } else {
                    // Compact Handheld: Module 1-7 Progress Stepper Top Bar + 4-Tab Workspace
                    if (uiState.activeSection == AppSection.GUIDE || uiState.activeSection == AppSection.PLAYGROUND) {
                        ModuleStepperTopBar(
                            uiState = uiState,
                            onSelectModule = viewModel::selectStepperModule,
                            onToggleJumpOverride = viewModel::toggleJumpOverride,
                            onRequestResetProgress = { showResetConfirm = true }
                        )
                    }

                    when (uiState.activeSection) {
                        AppSection.GUIDE -> GuideScreen(
                            uiState = uiState,
                            onSelectModule = viewModel::selectModule,
                            onRunExperiment = viewModel::runModuleExperiment,
                            onStartInteractiveModule = viewModel::startInteractiveModule,
                            onOpenGlossary = { showJargonGlossary = true },
                            modifier = Modifier.weight(1f)
                        )
                        AppSection.PLAYGROUND -> ChatPlaygroundScreen(
                            uiState = uiState,
                            onSetBotMode = viewModel::setBotMode,
                            onToggleLiveGemini = viewModel::toggleLiveGemini,
                            onToggleSearchGrounding = viewModel::setSearchGroundingEnabled,
                            onSendMessage = viewModel::sendMessage,
                            onSubmitCheckpoint = viewModel::submitCheckpoint,
                            onCompareMessage = viewModel::runCompare,
                            onClearChat = viewModel::clearChat,
                            onOpenKnowledgeBase = viewModel::openKnowledgeBaseTab,
                            onOpenSandbox = viewModel::openSandbox,
                            onLoadPromptToSandbox = viewModel::loadPromptIntoSandbox,
                            onFetchUrlToKb = { url -> viewModel.fetchAndAddUrlToKnowledgeBase(url, false) },
                            onIngestFiles = { uris -> viewModel.ingestFiles(uris, appendToNotes = true) },
                            modifier = Modifier.weight(1f)
                        )
                        AppSection.SANDBOX -> BotSandboxScreen(
                            uiState = uiState,
                            onUpdateSandboxPrompt = viewModel::updateSandboxPrompt,
                            onLoadDraftFromAcademy = viewModel::loadLatestDraftIntoSandbox,
                            onUpdateSandboxTemperature = viewModel::updateSandboxTemperature,
                            onSendSandboxMessage = viewModel::sendSandboxMessage,
                            onClearSandboxChat = viewModel::clearSandboxChat,
                            onApplyToMainBot = viewModel::applySandboxToMainBot,
                            modifier = Modifier.weight(1f)
                        )
                        AppSection.INSPECTOR -> InspectorScreen(
                            uiState = uiState,
                            themeMode = themeMode,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectTab = viewModel::selectInspectorTab,
                            onUpdateSystemPrompt = viewModel::updateSystemPrompt,
                            onApplyAcademyInstructor = viewModel::applyAcademyInstructorPreset,
                            onCyclePersona = viewModel::cyclePersona,
                            onSelectGeminiModel = viewModel::selectGeminiModel,
                            onUpdateTemperature = viewModel::updateTemperature,
                            onUpdateTopP = viewModel::updateTopP,
                            onUpdateFrequencyPenalty = viewModel::updateFrequencyPenalty,
                            onUpdatePresencePenalty = viewModel::updatePresencePenalty,
                            onResetSamplingDefaults = viewModel::resetSamplingToDefaults,
                            onSetSearchMethod = viewModel::setSearchMethod,
                            onUpdateKbNotes = viewModel::updateKbNotes,
                            onCycleSampleNotes = viewModel::cycleSampleNotes,
                            onIngestFiles = viewModel::ingestFiles,
                            onAppendSourceToNotes = viewModel::appendSourceToNotes,
                            onScrapeUrl = viewModel::scrapeUrl,
                            onRescrapeUrlSource = viewModel::rescrapeUrlSource,
                            onToggleKbSource = viewModel::toggleKbSource,
                            onDeleteKbSource = viewModel::deleteKbSource,
                            onSetSearchGroundingEnabled = viewModel::setSearchGroundingEnabled,
                            onSetCalcEnabled = viewModel::setCalcToolEnabled,
                            onSetClockEnabled = viewModel::setClockToolEnabled,
                            onAddCustomRule = viewModel::addCustomRule,
                            onDeleteCustomRule = viewModel::deleteCustomRule,
                            onRunEvals = viewModel::runEvalSuite,
                            onSelectQuizAnswer = viewModel::selectQuizAnswer,
                            onRetakeQuiz = viewModel::retakeQuiz,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademyTopHeader(
    uiState: AcademyUiState,
    isExpanded: Boolean,
    expandedViewMode: ExpandedViewMode,
    onExpandedViewModeChange: (ExpandedViewMode) -> Unit,
    onToggleSandboxPanel: () -> Unit,
    onOpenGlossary: () -> Unit,
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    var showThemeMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        AcademyTheme.colors.brandGradientStart,
                                        AcademyTheme.colors.brandGradientEnd
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "Chatbot Academy Logo",
                            tint = AcademyTheme.colors.brandOnGradient,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chatbot Academy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AcademyTheme.colors.toolAccent)
                            )
                            Text(
                                text = "Modules ${uiState.completedLabsCount}/7 · Evals ${uiState.config.evalScore}/4 · Quiz ${uiState.quizCorrectCount}/6",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isExpanded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow {
                            ExpandedViewMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = expandedViewMode == mode,
                                    onClick = { onExpandedViewModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ExpandedViewMode.entries.size),
                                    modifier = Modifier.testTag("expanded_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Surface(
                            onClick = onToggleSandboxPanel,
                            shape = RoundedCornerShape(10.dp),
                            color = if (uiState.showSandboxPanel) AcademyTheme.colors.toolAccent else AcademyTheme.colors.toolContainer,
                            border = BorderStroke(1.dp, AcademyTheme.colors.toolAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_sandbox_panel_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = "Toggle Test Your Bot Sandbox",
                                    tint = if (uiState.showSandboxPanel) MaterialTheme.colorScheme.onTertiary else AcademyTheme.colors.onToolContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Test Your Bot",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.showSandboxPanel) MaterialTheme.colorScheme.onTertiary else AcademyTheme.colors.onToolContainer
                                )
                            }
                        }
                    }
                }

                // Plain-English AI Glossary Help Button
                IconButton(
                    onClick = onOpenGlossary,
                    modifier = Modifier.testTag("jargon_help_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.jargon_glossary_button_desc),
                        tint = AcademyTheme.colors.llmAccent
                    )
                }

                // Theme Switcher Button (Light / Dark / Cyberpunk)
                Box {
                    Surface(
                        onClick = { showThemeMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_switcher_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = when (themeMode) {
                                    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                    AppThemeMode.CYBERPUNK -> Icons.Rounded.ElectricBolt
                                },
                                contentDescription = "Switch theme (${themeMode.label})",
                                tint = AcademyTheme.colors.llmAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = themeMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showThemeMenu,
                        onDismissRequest = { showThemeMenu = false }
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val isSelected = mode == themeMode
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when (mode) {
                                                        AppThemeMode.LIGHT -> CobaltPrimary
                                                        AppThemeMode.DARK -> NightSurfaceVariant
                                                        AppThemeMode.CYBERPUNK -> CyberMagenta
                                                    }
                                                )
                                        )
                                        if (mode == AppThemeMode.CYBERPUNK) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(CyberCyan)
                                            )
                                        }
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                            AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                            AppThemeMode.CYBERPUNK -> Icons.Rounded.ElectricBolt
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) AcademyTheme.colors.llmAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = AcademyTheme.colors.llmAccent
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectThemeMode(mode)
                                    showThemeMenu = false
                                },
                                modifier = Modifier.testTag("theme_option_${mode.wireValue}")
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = if (userEmail != null) "Sign out ($userEmail)" else "Sign out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
