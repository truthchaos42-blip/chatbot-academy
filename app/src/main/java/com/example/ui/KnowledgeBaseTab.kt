package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurriculumCatalog
import com.example.data.KnowledgeSourceDoc
import com.example.data.SearchMethod
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.MonoFontFamily

private val SAMPLE_SCRAPE_URLS = listOf(
    "Example.com" to "https://example.com",
    "Wikipedia: Chatbot" to "https://en.wikipedia.org/wiki/Chatbot",
    "Wikipedia: RAG" to "https://en.wikipedia.org/wiki/Retrieval-augmented_generation"
)

@Composable
internal fun KnowledgeBaseTab(
    uiState: AcademyUiState,
    onSetSearchMethod: (SearchMethod) -> Unit,
    onUpdateKbNotes: (String) -> Unit,
    onCycleSampleNotes: () -> Unit,
    onIngestFiles: (List<Uri>, Boolean) -> Unit,
    onAppendSourceToNotes: (KnowledgeSourceDoc) -> Unit,
    onScrapeUrl: (String, Boolean) -> Unit,
    onRescrapeUrlSource: (KnowledgeSourceDoc) -> Unit,
    onToggleKbSource: (String, Boolean) -> Unit,
    onDeleteKbSource: (String) -> Unit
) {
    var urlInput by rememberSaveable { mutableStateOf("") }
    var appendToNotes by rememberSaveable { mutableStateOf(false) }

    val activeSourcesCount = uiState.kbSources.count { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Reusable File Picker Component (TXT, PDF, DOCX -> extract & append to Knowledge Base Notes)
        KnowledgeFilePickerCard(
            isProcessing = uiState.isIngesting,
            processingStatus = uiState.ingestingStatus,
            lastImportSummary = uiState.lastFileImportSummary,
            onFilesSelected = onIngestFiles,
            buttonTestTag = "kb_upload_file_button"
        )

        // 2. Prominent Website URL Scraper & Ingestion Card
        InspectorCard(
            title = "Scrape & Ingest Website URL",
            trailing = "Live Web -> RAG"
        ) {
            Text(
                text = "Enter any public http:// or https:// webpage URL to fetch, clean, and index its content directly into your bot's Knowledge Base.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Website URL") },
                placeholder = { Text("https://example.com/article", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = AcademyTheme.colors.llmAccent
                    )
                },
                trailingIcon = {
                    if (urlInput.isNotEmpty()) {
                        IconButton(
                            onClick = { urlInput = "" },
                            modifier = Modifier.testTag("clear_url_input_button")
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear URL")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(
                    onGo = {
                        if (!uiState.isIngesting && urlInput.isNotBlank()) {
                            onScrapeUrl(urlInput, appendToNotes)
                            urlInput = ""
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kb_url_input")
            )

            // Quick example URL chips for instant testing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SAMPLES:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SAMPLE_SCRAPE_URLS.forEach { (label, url) ->
                    AssistChip(
                        onClick = { urlInput = url },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.testTag("sample_url_chip_${label.take(10)}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = appendToNotes,
                    onCheckedChange = { appendToNotes = it },
                    modifier = Modifier.testTag("append_url_to_notes_checkbox")
                )
                Text(
                    text = "Also copy key lines into editable Quick Notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = {
                    onScrapeUrl(urlInput, appendToNotes)
                    urlInput = ""
                },
                enabled = !uiState.isIngesting && urlInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("kb_scrape_ingest_button")
            ) {
                if (uiState.isIngesting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(uiState.ingestingStatus ?: "Fetching webpage...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.TravelExplore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Scrape & Ingest URL into Knowledge Base")
                }
            }
        }

        // 3. Ingested Sources Library (URLs & Documents with Expandable Preview & Re-Scrape)
        InspectorCard(
            title = "Ingested Knowledge Sources",
            trailing = "$activeSourcesCount active / ${uiState.kbSources.size} total"
        ) {
            if (uiState.kbSources.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No web pages or files ingested yet. Paste a URL above or upload a TXT/PDF/DOCX file to index it for RAG retrieval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.kbSources.forEach { source ->
                        ExpandableKbSourceCard(
                            source = source,
                            isBusy = uiState.isIngesting,
                            onToggle = { onToggleKbSource(source.id, it) },
                            onAppendToNotes = { onAppendSourceToNotes(source) },
                            onRescrape = { onRescrapeUrlSource(source) },
                            onDelete = { onDeleteKbSource(source.id) }
                        )
                    }
                }
            }
        }

        // 4. Retrieval Search Method & Editable Quick Notes
        InspectorCard(
            title = "RAG Search Method & Quick Notes",
            trailing = CurriculumCatalog.SAMPLE_NOTES[uiState.config.notesPresetIndex.coerceIn(0, CurriculumCatalog.SAMPLE_NOTES.lastIndex)].label
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.searchMethod == SearchMethod.EXACT,
                    onClick = { onSetSearchMethod(SearchMethod.EXACT) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("kb_search_exact_button")
                ) {
                    Text("Exact Words", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = uiState.searchMethod == SearchMethod.EMBEDDINGS,
                    onClick = { onSetSearchMethod(SearchMethod.EMBEDDINGS) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("kb_search_embeddings_button")
                ) {
                    Text("Meaning (Embeddings)", style = MaterialTheme.typography.labelSmall)
                }
            }

            Text(
                text = "Synonyms: internet≈wifi, code≈password, open≈hours, coffee≈latte, boss≈supervisor",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Manual Quick Notes",
                    style = MaterialTheme.typography.labelMedium
                )
                OutlinedButton(
                    onClick = onCycleSampleNotes,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("kb_switch_sample_button")
                ) {
                    Text("Switch sample", style = MaterialTheme.typography.labelSmall)
                }
            }

            OutlinedTextField(
                value = uiState.config.kbNotes,
                onValueChange = onUpdateKbNotes,
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kb_manual_notes_input")
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ExpandableKbSourceCard(
    source: KnowledgeSourceDoc,
    isBusy: Boolean,
    onToggle: (Boolean) -> Unit,
    onAppendToNotes: () -> Unit,
    onRescrape: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember(source.id) { mutableStateOf(false) }
    val isUrl = source.sourceType == "URL"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (source.enabled) AcademyTheme.colors.llmAccent.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isUrl) Icons.Rounded.Language else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = if (source.enabled) AcademyTheme.colors.llmAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (isUrl) AcademyTheme.colors.toolContainer else AcademyTheme.colors.llmContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = source.sourceType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isUrl) AcademyTheme.colors.onToolContainer else AcademyTheme.colors.onLlmContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = source.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${source.lineCount} lines · ${source.origin}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = source.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("kb_toggle_source_${source.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { expanded = !expanded },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("kb_preview_source_${source.id}")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (expanded) "Hide Preview" else "Preview Content", style = MaterialTheme.typography.labelSmall)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAppendToNotes,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("kb_append_notes_${source.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PostAdd,
                            contentDescription = "Append text to Knowledge Base Notes",
                            tint = AcademyTheme.colors.toolAccent
                        )
                    }
                    if (isUrl) {
                        IconButton(
                            onClick = onRescrape,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("kb_rescrape_source_${source.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Re-scrape URL",
                                tint = AcademyTheme.colors.llmAccent
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("kb_delete_source_${source.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete knowledge source",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val previewText = source.extractedContent
                            .lines()
                            .take(15)
                            .joinToString("\n")
                            .let {
                                if (source.lineCount > 15) "$it\n... (+${source.lineCount - 15} more lines indexed)"
                                else it
                            }
                        Text(
                            text = previewText,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
