package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WorkspaceConfigDoc(
    @DocumentId val id: String = "config",
    val userId: String = "",
    val botMode: String = "llm",
    val liveGeminiEnabled: Boolean = true,
    val systemPrompt: String = CurriculumCatalog.PERSONAS[0].prompt,
    val personaIndex: Int = 0,
    val temperature: Double = 0.4,
    val topP: Double = 0.9,
    val frequencyPenalty: Double = 0.0,
    val presencePenalty: Double = 0.0,
    val searchMethod: String = "exact",
    val kbNotes: String = CurriculumCatalog.SAMPLE_NOTES[0].text,
    val notesPresetIndex: Int = 0,
    val calcToolEnabled: Boolean = true,
    val clockToolEnabled: Boolean = true,
    val completedModules: List<String> = emptyList(),
    val evalScore: Int = 0,
    val quizAnswers: List<Long> = List(6) { -1L },
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomRuleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val keywords: List<String> = emptyList(),
    val reply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KnowledgeSourceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceType: String = "TXT",
    val origin: String = "",
    val extractedContent: String = "",
    val lineCount: Int = 0,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class BotMode(val wireValue: String) {
    RULE("rule"),
    LLM("llm");

    companion object {
        fun fromWire(raw: String): BotMode =
            entries.firstOrNull { it.wireValue == raw } ?: RULE
    }
}

enum class SearchMethod(val wireValue: String) {
    EXACT("exact"),
    EMBEDDINGS("embeddings");

    companion object {
        fun fromWire(raw: String): SearchMethod =
            entries.firstOrNull { it.wireValue == raw } ?: EXACT
    }
}

enum class BadgeKind {
    NEUTRAL,
    TOOL,
    KB,
    WARN
}

data class MessageBadge(
    val label: String,
    val kind: BadgeKind = BadgeKind.NEUTRAL
)

enum class GeminiModelOption(
    val modelId: String,
    val label: String,
    val subtitle: String
) {
    GENERAL("gemini-3.8-flash", "3.8 Flash", "General & Search"),
    FAST("gemini-3.5-flash-lite", "3.5 Flash-Lite", "Fast responses"),
    DEEP("gemini-4-argon", "4 Argon", "Deep reasoning");

    companion object {
        fun fromId(id: String): GeminiModelOption =
            entries.firstOrNull { it.modelId == id } ?: GENERAL
    }
}

data class GroundingSource(
    val title: String,
    val uri: String
)

data class GroundingInfo(
    val searchQueries: List<String> = emptyList(),
    val sources: List<GroundingSource> = emptyList()
) {
    val isNotEmpty: Boolean get() = searchQueries.isNotEmpty() || sources.isNotEmpty()
}

data class BotReplyResult(
    val text: String,
    val matchedRuleId: String? = null,
    val badges: List<MessageBadge> = emptyList(),
    val debug: String = "",
    val grounding: GroundingInfo? = null
)

const val MAX_USER_INPUT_CHARS = 2000

enum class ModuleProgressStatus(val label: String) {
    LOCKED("Locked"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed")
}

data class StructuredTutorLesson(
    val moduleNumber: Int,
    val moduleTitle: String,
    val feedbackOnPreviousAnswer: String? = null,
    val checkpointPassed: Boolean = false,
    val coreConcept: String,
    val keyRules: List<String>,
    val exampleScenario: String,
    val checkpointPrompt: String
)

data class SandboxMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val badge: String? = null,
    val isStreaming: Boolean = false
)

sealed interface ChatEntry {
    val id: String

    data class User(
        override val id: String,
        val text: String
    ) : ChatEntry

    data class Bot(
        override val id: String,
        val mode: BotMode,
        val text: String,
        val badges: List<MessageBadge>,
        val grounding: GroundingInfo? = null,
        val isStreaming: Boolean = false
    ) : ChatEntry

    data class StructuredLesson(
        override val id: String,
        val lesson: StructuredTutorLesson,
        val badges: List<MessageBadge> = emptyList(),
        val submittedAnswer: String? = null
    ) : ChatEntry

    data class Compare(
        override val id: String,
        val ruleReply: BotReplyResult,
        val llmReply: BotReplyResult,
        val temperatureLabel: String
    ) : ChatEntry
}

data class MemoryTurn(
    val role: String, // "user" or "assistant"
    val text: String,
    val tokens: Int
)

data class MemoryWindow(
    val kept: List<MemoryTurn>,
    val usedTokens: Int,
    val droppedCount: Int
)

data class KeywordRule(
    val id: String,
    val keywords: List<String>,
    val reply: String,
    val isBuiltIn: Boolean
)

data class KbHit(
    val line: String,
    val sourceLabel: String,
    val score: Double
)

data class CalcResult(
    val expr: String,
    val result: String
)

data class PersonaPreset(
    val name: String,
    val prompt: String
)

data class SampleNotesPreset(
    val label: String,
    val text: String
)

data class ComparisonRow(
    val col1: String,
    val col2: String,
    val col3: String? = null
)

data class GuideModule(
    val id: String,
    val moduleNumber: Int? = null,
    val shortTitle: String,
    val tag: String,
    val title: String,
    val introParagraphs: List<String>,
    val analogyTitle: String?,
    val analogyBody: String?,
    val bulletPoints: List<String> = emptyList(),
    val exampleQuote: String? = null,
    val checkpointTask: String? = null,
    val tableHeaders: List<String> = emptyList(),
    val tableRows: List<ComparisonRow> = emptyList(),
    val extraHeading: String? = null,
    val extraBullets: List<String> = emptyList(),
    val experimentTitle: String,
    val experimentSteps: List<String>
)

data class QuizQuestion(
    val index: Int,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String
)

data class EvalCheckResult(
    val name: String,
    val prompt: String,
    val passed: Boolean,
    val detail: String
)

data class IngestedDocument(
    val title: String,
    val sourceType: String,
    val origin: String,
    val extractedContent: String,
    val lineCount: Int
)
