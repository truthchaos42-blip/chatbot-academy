package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurriculumCatalog
import com.example.data.ModuleProgressStatus
import com.example.ui.theme.AcademyTheme

/**
 * Compact Top Progress Stepper Bar for handheld phones (Modules 1-7 + status badges + Jump Override + Reset).
 */
@Composable
fun ModuleStepperTopBar(
    uiState: AcademyUiState,
    onSelectModule: (Int) -> Unit,
    onToggleJumpOverride: (Boolean) -> Unit,
    onRequestResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Controls row: Progress summary, Jump to Module toggle, Reset Progress
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Curriculum ${uiState.completedModuleNumbers.size}/7",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = uiState.jumpOverrideEnabled,
                        onClick = { onToggleJumpOverride(!uiState.jumpOverrideEnabled) },
                        label = {
                            Text(
                                text = "Jump to Module",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.jumpOverrideEnabled) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcademyTheme.colors.ruleContainer,
                            selectedLabelColor = AcademyTheme.colors.onRuleContainer,
                            selectedLeadingIconColor = AcademyTheme.colors.onRuleContainer
                        ),
                        modifier = Modifier.testTag("jump_module_override_toggle")
                    )

                    IconButton(
                        onClick = onRequestResetProgress,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reset_progress_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset Progress",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Horizontal Module 1-7 Stepper Pills with Locked / In Progress / Completed badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (num in 1..7) {
                    val status = uiState.moduleStatus(num)
                    val isActive = uiState.activeModuleNumber == num
                    val isClickable = status != ModuleProgressStatus.LOCKED || uiState.jumpOverrideEnabled
                    val shortName = CurriculumCatalog.GUIDE_MODULES
                        .firstOrNull { it.moduleNumber == num }
                        ?.shortTitle
                        ?: "Module $num"

                    val containerColor = when {
                        isActive -> AcademyTheme.colors.llmAccent
                        status == ModuleProgressStatus.COMPLETED -> AcademyTheme.colors.toolContainer
                        status == ModuleProgressStatus.IN_PROGRESS -> AcademyTheme.colors.llmContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val contentColor = when {
                        isActive -> AcademyTheme.colors.onLlmAccent
                        status == ModuleProgressStatus.COMPLETED -> AcademyTheme.colors.onToolContainer
                        status == ModuleProgressStatus.IN_PROGRESS -> AcademyTheme.colors.onLlmContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val borderColor = when {
                        isActive -> AcademyTheme.colors.llmAccent
                        status == ModuleProgressStatus.COMPLETED -> AcademyTheme.colors.toolAccent.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }

                    Surface(
                        onClick = { onSelectModule(num) },
                        shape = RoundedCornerShape(10.dp),
                        color = containerColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics { stateDescription = "$shortName, ${status.label}" }
                            .testTag("stepper_module_$num")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = when (status) {
                                    ModuleProgressStatus.COMPLETED -> Icons.Rounded.CheckCircle
                                    ModuleProgressStatus.IN_PROGRESS -> Icons.Rounded.PlayCircle
                                    ModuleProgressStatus.LOCKED -> if (isClickable) Icons.Rounded.LockOpen else Icons.Rounded.Lock
                                },
                                contentDescription = status.label,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Column {
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
                                    maxLines = 1
                                )
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Expanded Left Sidebar Module 1-7 Progress Stepper for tablets & foldables.
 */
@Composable
fun ModuleStepperSidebar(
    uiState: AcademyUiState,
    onSelectModule: (Int) -> Unit,
    onToggleJumpOverride: (Boolean) -> Unit,
    onRequestResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .width(224.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "7-Module Progress",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${uiState.completedModuleNumbers.size} of 7 checkpoints passed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Jump to Module override switch
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jump to Module",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.jumpOverrideEnabled) "All unlocked" else "Guided lock",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.jumpOverrideEnabled,
                        onCheckedChange = onToggleJumpOverride,
                        modifier = Modifier.testTag("jump_module_override_toggle")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (num in 1..7) {
                    val status = uiState.moduleStatus(num)
                    val isActive = uiState.activeModuleNumber == num
                    val guide = CurriculumCatalog.GUIDE_MODULES.firstOrNull { it.moduleNumber == num }
                    val shortName = guide?.shortTitle ?: "Module $num"

                    val bg = when {
                        isActive -> AcademyTheme.colors.llmAccent
                        status == ModuleProgressStatus.COMPLETED -> AcademyTheme.colors.toolContainer
                        status == ModuleProgressStatus.IN_PROGRESS -> AcademyTheme.colors.llmContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val fg = when {
                        isActive -> AcademyTheme.colors.onLlmAccent
                        status == ModuleProgressStatus.COMPLETED -> AcademyTheme.colors.onToolContainer
                        status == ModuleProgressStatus.IN_PROGRESS -> AcademyTheme.colors.onLlmContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        onClick = { onSelectModule(num) },
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) AcademyTheme.colors.llmAccent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .semantics { stateDescription = "$shortName, ${status.label}" }
                            .testTag("stepper_module_$num")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when (status) {
                                    ModuleProgressStatus.COMPLETED -> Icons.Rounded.CheckCircle
                                    ModuleProgressStatus.IN_PROGRESS -> Icons.Rounded.PlayCircle
                                    ModuleProgressStatus.LOCKED -> if (uiState.jumpOverrideEnabled) Icons.Rounded.LockOpen else Icons.Rounded.Lock
                                },
                                contentDescription = status.label,
                                tint = fg,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onRequestResetProgress,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_progress_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Reset Progress", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun ResetProgressConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Academy Progress?") },
        text = {
            Text(
                "This will clear all completed modules (1–7), lock progress back to Module 1, reset your Academy conversation history, and clear saved Sandbox drafts. Continue?"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_reset_progress_button")
            ) {
                Text("Reset Progress")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_reset_progress_button")
            ) {
                Text("Cancel")
            }
        },
        modifier = Modifier.testTag("reset_progress_confirm_dialog")
    )
}
