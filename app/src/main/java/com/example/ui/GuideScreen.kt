package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurriculumCatalog
import com.example.ui.theme.AcademyTheme

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

@Composable
fun GuideScreen(
    uiState: AcademyUiState,
    onSelectModule: (Int) -> Unit,
    onRunExperiment: (String) -> Unit,
    onStartInteractiveModule: (Int) -> Unit,
    onOpenGlossary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val modules = CurriculumCatalog.GUIDE_MODULES
    val currentIdx = uiState.currentModuleIndex.coerceIn(0, modules.lastIndex)
    val module = modules[currentIdx]
    val isCompleted = uiState.isGuideModuleCompleted(module)
    val spokenGuideText = buildString {
        append(module.title).append(". ")
        module.introParagraphs.forEach { append(it).append(" ") }
        if (module.analogyTitle != null && module.analogyBody != null) {
            append(module.analogyTitle).append(": ").append(module.analogyBody).append(" ")
        }
        module.bulletPoints.forEach { append(it).append(". ") }
        if (!module.exampleQuote.isNullOrBlank()) {
            append("Example: ").append(module.exampleQuote)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Horizontal module selector strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modules.forEachIndexed { idx, mod ->
                        val done = uiState.isGuideModuleCompleted(mod)
                        val selected = idx == currentIdx
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectModule(idx) },
                            label = { Text(mod.shortTitle, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = if (done) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Completed",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AcademyTheme.colors.llmAccent,
                                selectedLabelColor = AcademyTheme.colors.onLlmAccent,
                                selectedLeadingIconColor = AcademyTheme.colors.onLlmAccent,
                                containerColor = if (done) AcademyTheme.colors.toolContainer else MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = if (done) AcademyTheme.colors.onToolContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                iconColor = AcademyTheme.colors.toolAccent
                            ),
                            modifier = Modifier.testTag("module_pill_${mod.id}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // Scrollable lesson content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact editorial hero banner on Module 1
            if (currentIdx == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_academy_hero_1795490986926),
                        contentDescription = "AI Chatbot Academy Desk",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xD90F172A), Color(0x400F172A))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Beginner's Interactive Guide",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${uiState.completedLabsCount} of 7 hands-on labs completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
                BeginnerQuickStartCard(
                    completedCount = uiState.completedLabsCount,
                    onStartFirstLesson = { onStartInteractiveModule(1) },
                    onOpenGlossary = onOpenGlossary
                )
            }

            // Module tag, Listen Aloud button & headline
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = AcademyTheme.colors.llmContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = module.tag.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = AcademyTheme.colors.onLlmContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    ReadAloudButton(
                        textToSpeak = spokenGuideText,
                        compact = true,
                        testTag = "guide_read_aloud_button_${module.id}"
                    )
                }
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
            }

            // Intro paragraphs
            module.introParagraphs.forEach { para ->
                Text(
                    text = para,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Bullet points (if any)
            if (module.bulletPoints.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        module.bulletPoints.forEach { bullet ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AcademyTheme.colors.llmAccent
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Analogy callout box
            if (module.analogyTitle != null && module.analogyBody != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AcademyTheme.colors.ruleContainer,
                    border = BorderStroke(1.dp, AcademyTheme.colors.ruleAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = AcademyTheme.colors.onRuleContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = module.analogyTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.onRuleContainer
                            )
                        }
                        Text(
                            text = module.analogyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AcademyTheme.colors.onRuleContainer
                        )
                    }
                }
            }

            // Concrete Example quote (if any)
            if (!module.exampleQuote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = AcademyTheme.colors.llmAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CONCRETE EXAMPLE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.llmAccent
                            )
                            Text(
                                text = module.exampleQuote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Mandatory Hands-On Checkpoint card (for Modules 1-7)
            if (!module.checkpointTask.isNullOrBlank() && module.moduleNumber != null) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                tint = AcademyTheme.colors.onLlmContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Hands-On Checkpoint (Module ${module.moduleNumber})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.onLlmContainer
                            )
                        }
                        Text(
                            text = module.checkpointTask,
                            style = MaterialTheme.typography.bodySmall,
                            color = AcademyTheme.colors.onLlmContainer
                        )
                        FilledTonalButton(
                            onClick = { onStartInteractiveModule(module.moduleNumber) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AcademyTheme.colors.llmAccent,
                                contentColor = AcademyTheme.colors.onLlmAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_instructor_module_${module.moduleNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Start Module ${module.moduleNumber} with Instructor",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Comparison / Glossary table
            if (module.tableHeaders.isNotEmpty() && module.tableRows.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            module.tableHeaders.forEachIndexed { i, h ->
                                Text(
                                    text = h,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(if (i == 0) 0.9f else 1.2f)
                                )
                            }
                        }
                        module.tableRows.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = row.col1,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = row.col2,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1.2f)
                                )
                                if (row.col3 != null) {
                                    Text(
                                        text = row.col3,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Extra section (30-Minute Lesson Plan on Glossary)
            if (module.extraHeading != null && module.extraBullets.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = module.extraHeading,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        module.extraBullets.forEach { step ->
                            Text(
                                text = "• $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Hands-On Lab Experiment Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AcademyTheme.colors.toolContainer,
                border = BorderStroke(1.dp, AcademyTheme.colors.toolAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = null,
                                tint = AcademyTheme.colors.onToolContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = module.experimentTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcademyTheme.colors.onToolContainer
                            )
                        }
                        if (isCompleted) {
                            Surface(
                                color = AcademyTheme.colors.toolAccent,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Completed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    module.experimentSteps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = AcademyTheme.colors.onToolContainer
                        )
                    }

                    Button(
                        onClick = { onRunExperiment(module.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcademyTheme.colors.toolAccent,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_lab_button_${module.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Run This Experiment in Lab",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Bottom previous/next bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onSelectModule(currentIdx - 1) },
                        enabled = currentIdx > 0,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("prev_module_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous module",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Prev")
                    }

                    Text(
                        text = "Section ${currentIdx + 1} of ${modules.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = { onSelectModule(currentIdx + 1) },
                        enabled = currentIdx < modules.lastIndex,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("next_module_button")
                    ) {
                        Text("Next")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Next module",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
