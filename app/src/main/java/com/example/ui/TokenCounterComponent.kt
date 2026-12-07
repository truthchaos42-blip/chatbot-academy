package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MAX_USER_INPUT_CHARS
import com.example.ui.theme.AcademyTheme
import com.example.ui.theme.MonoFontFamily
import kotlin.math.ceil

const val CHARS_PER_TOKEN_ESTIMATE = 4
const val MAX_MESSAGE_TOKENS = MAX_USER_INPUT_CHARS / CHARS_PER_TOKEN_ESTIMATE

enum class TokenBudgetStatus {
    SAFE,
    CAUTION,
    LIMIT
}

data class TokenBudgetMetrics(
    val charCount: Int,
    val messageTokens: Int,
    val activeContextTokens: Int,
    val projectedContextTokens: Int,
    val contextLimitTokens: Int,
    val maxMessageTokens: Int,
    val contextFillFraction: Float,
    val messageFillFraction: Float,
    val status: TokenBudgetStatus
)

/**
 * Estimates LLM token count from character length using the ~4 characters/token rule of thumb.
 */
fun estimateMessageTokens(text: String): Int {
    if (text.isEmpty()) return 0
    return ceil(text.length.toDouble() / CHARS_PER_TOKEN_ESTIMATE.toDouble()).toInt()
}

fun calculateTokenBudgetMetrics(
    text: String,
    activeContextTokens: Int = 0,
    contextLimitTokens: Int = MAX_MESSAGE_TOKENS,
    maxChars: Int = MAX_USER_INPUT_CHARS
): TokenBudgetMetrics {
    val safeChars = text.length.coerceAtLeast(0)
    val maxMsgTokens = (maxChars / CHARS_PER_TOKEN_ESTIMATE).coerceAtLeast(1)
    val safeLimit = contextLimitTokens.coerceAtLeast(1)
    val safeActive = activeContextTokens.coerceAtLeast(0)
    val msgTokens = estimateMessageTokens(text)
    val projected = safeActive + msgTokens

    val contextFraction = (safeActive.toFloat() / safeLimit.toFloat()).coerceIn(0f, 1f)
    val totalFraction = (projected.toFloat() / safeLimit.toFloat()).coerceIn(0f, 1f)
    val messageSliceFraction = (totalFraction - contextFraction).coerceIn(0f, 1f)

    val status = when {
        safeChars >= maxChars || msgTokens >= maxMsgTokens -> TokenBudgetStatus.LIMIT
        projected > safeLimit || safeChars >= (maxChars * 0.85).toInt() || totalFraction >= 0.8f -> TokenBudgetStatus.CAUTION
        else -> TokenBudgetStatus.SAFE
    }

    return TokenBudgetMetrics(
        charCount = safeChars,
        messageTokens = msgTokens,
        activeContextTokens = safeActive,
        projectedContextTokens = projected,
        contextLimitTokens = safeLimit,
        maxMessageTokens = maxMsgTokens,
        contextFillFraction = contextFraction,
        messageFillFraction = messageSliceFraction,
        status = status
    )
}

/**
 * Visual LLM token counter and context-budget progress bar (~4 chars/token) for message composers.
 */
@Composable
fun MessageTokenCounterBar(
    text: String,
    modifier: Modifier = Modifier,
    activeContextTokens: Int = 0,
    contextLimitTokens: Int = MAX_MESSAGE_TOKENS,
    contextLabel: String? = null,
    tokenCounterTestTag: String = "message_token_counter",
    charCounterTestTag: String = "message_char_counter"
) {
    val metrics = calculateTokenBudgetMetrics(
        text = text,
        activeContextTokens = activeContextTokens,
        contextLimitTokens = contextLimitTokens,
        maxChars = MAX_USER_INPUT_CHARS
    )

    val targetAccent = when (metrics.status) {
        TokenBudgetStatus.LIMIT -> MaterialTheme.colorScheme.error
        TokenBudgetStatus.CAUTION -> AcademyTheme.colors.ruleAccent
        TokenBudgetStatus.SAFE -> AcademyTheme.colors.toolAccent
    }
    val barColor by animateColorAsState(
        targetValue = targetAccent,
        label = "tokenBarColor"
    )
    val pillBg = when (metrics.status) {
        TokenBudgetStatus.LIMIT -> MaterialTheme.colorScheme.errorContainer
        TokenBudgetStatus.CAUTION -> AcademyTheme.colors.ruleContainer
        TokenBudgetStatus.SAFE -> AcademyTheme.colors.toolContainer
    }
    val pillFg = when (metrics.status) {
        TokenBudgetStatus.LIMIT -> MaterialTheme.colorScheme.onErrorContainer
        TokenBudgetStatus.CAUTION -> AcademyTheme.colors.onRuleContainer
        TokenBudgetStatus.SAFE -> AcademyTheme.colors.onToolContainer
    }

    val animatedContextFraction by animateFloatAsState(
        targetValue = metrics.contextFillFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "contextFillFraction"
    )
    val animatedTotalFraction by animateFloatAsState(
        targetValue = (metrics.contextFillFraction + metrics.messageFillFraction).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "totalFillFraction"
    )

    val a11yDescription = stringResource(R.string.token_counter_content_description)
    val windowHint = when {
        metrics.charCount >= MAX_USER_INPUT_CHARS ->
            "Max ${metrics.maxMessageTokens}-token input cap reached"
        activeContextTokens > 0 && metrics.projectedContextTokens > metrics.contextLimitTokens ->
            "${contextLabel ?: "Window"}: ${metrics.projectedContextTokens}/${metrics.contextLimitTokens} tok (trims oldest)"
        activeContextTokens > 0 ->
            "${contextLabel ?: "Window"}: ${metrics.projectedContextTokens}/${metrics.contextLimitTokens} tok"
        contextLabel != null ->
            "$contextLabel · max ${metrics.contextLimitTokens} tok"
        else ->
            "~4 chars/tok · budget ${metrics.contextLimitTokens} tok"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = a11yDescription },
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                Surface(
                    color = pillBg,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag(tokenCounterTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DataUsage,
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "~${metrics.messageTokens} tok",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pillFg,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = windowHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (metrics.status == TokenBudgetStatus.SAFE) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        barColor
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${metrics.charCount} / $MAX_USER_INPUT_CHARS",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = if (metrics.status == TokenBudgetStatus.SAFE) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    barColor
                },
                modifier = Modifier.testTag(charCounterTestTag)
            )
        }

        // Dual-segment visual context & message token meter
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (animatedTotalFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedTotalFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
            if (animatedContextFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedContextFraction)
                        .fillMaxHeight()
                        .background(AcademyTheme.colors.llmAccent.copy(alpha = 0.65f))
                )
            }
        }
    }
}
