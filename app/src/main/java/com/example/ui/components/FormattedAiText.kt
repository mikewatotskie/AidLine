package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFirstAidColors

sealed interface FormattedBlock {
    data class Heading(val text: String) : FormattedBlock
    data class Bullet(val text: String) : FormattedBlock
    data class Numbered(val number: String, val text: String) : FormattedBlock
    data class Paragraph(val text: String) : FormattedBlock
}

object AiTextFormatter {
    private val bulletRegex = Regex("^\\s*(?:\\*|\\-|•)\\s+(.*)$")
    private val numberedRegex = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")
    private val headingHashRegex = Regex("^\\s*#{1,6}\\s+(.*)$")
    private val boldOnlyLineRegex = Regex("^\\s*(?:\\*\\s*)?\\*\\*(.+?)\\*\\*\\s*:?\\s*$")

    fun parseBlocks(raw: String): List<FormattedBlock> {
        val lines = raw.replace("\r\n", "\n").lines()
        val blocks = mutableListOf<FormattedBlock>()

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            // Skip raw section label duplicates if streaming
            if (trimmed.equals("GENERAL REFERENCE:", ignoreCase = true) ||
                trimmed.equals("WHEN TO SEEK HELP:", ignoreCase = true) ||
                trimmed.equals("SOURCE NOTE:", ignoreCase = true)
            ) {
                blocks.add(FormattedBlock.Heading(trimmed.removeSuffix(":")))
                continue
            }

            // Markdown heading (# Heading)
            val hashMatch = headingHashRegex.matchEntire(trimmed)
            if (hashMatch != null) {
                val clean = stripRawMarkers(hashMatch.groupValues[1])
                if (clean.isNotEmpty()) blocks.add(FormattedBlock.Heading(clean))
                continue
            }

            // Standalone bold section line like "* **Tools & Protective Gear:**" or "**Medications:**"
            val boldOnlyMatch = boldOnlyLineRegex.matchEntire(trimmed)
            if (boldOnlyMatch != null) {
                val clean = stripRawMarkers(boldOnlyMatch.groupValues[1]).removeSuffix(":").trim()
                if (clean.isNotEmpty()) blocks.add(FormattedBlock.Heading(clean))
                continue
            }

            // Bullet line (* item, - item, • item)
            val bulletMatch = bulletRegex.matchEntire(trimmed)
            if (bulletMatch != null) {
                val content = bulletMatch.groupValues[1].trim()
                // Handle nested heading bullet like "* **Tools:**"
                val nestedBold = boldOnlyLineRegex.matchEntire(content)
                if (nestedBold != null) {
                    val clean = stripRawMarkers(nestedBold.groupValues[1]).removeSuffix(":").trim()
                    if (clean.isNotEmpty()) blocks.add(FormattedBlock.Heading(clean))
                } else if (content.isNotEmpty()) {
                    blocks.add(FormattedBlock.Bullet(content))
                }
                continue
            }

            // Numbered line (1. item)
            val numberedMatch = numberedRegex.matchEntire(trimmed)
            if (numberedMatch != null) {
                val num = numberedMatch.groupValues[1]
                val content = numberedMatch.groupValues[2].trim()
                if (content.isNotEmpty()) {
                    blocks.add(FormattedBlock.Numbered(num, content))
                }
                continue
            }

            blocks.add(FormattedBlock.Paragraph(trimmed))
        }

        return blocks
    }

    /**
     * Converts inline **bold** segments into bold SpanStyles and strips any leftover stray '*' or '`'.
     */
    fun toStyledInlineText(text: String): AnnotatedString {
        return buildAnnotatedString {
            val boldPattern = Regex("\\*\\*(.+?)\\*\\*")
            var cursor = 0
            for (match in boldPattern.findAll(text)) {
                if (match.range.first > cursor) {
                    append(cleanStrayMarkdown(text.substring(cursor, match.range.first)))
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(cleanStrayMarkdown(match.groupValues[1]))
                }
                cursor = match.range.last + 1
            }
            if (cursor < text.length) {
                append(cleanStrayMarkdown(text.substring(cursor)))
            }
        }
    }

    fun sanitizePlainPreview(raw: String): String {
        return raw
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("^\\s*[*•\\-]\\s+", RegexOption.MULTILINE), "• ")
            .replace(Regex("^\\s*#{1,6}\\s+", RegexOption.MULTILINE), "")
            .replace("*", "")
            .replace("`", "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun stripRawMarkers(text: String): String {
        return text.replace("**", "").replace("*", "").replace("`", "").trim()
    }

    private fun cleanStrayMarkdown(segment: String): String {
        // Remove stray single/double asterisks and backticks so users never see raw '*' symbols
        return segment
            .replace("**", "")
            .replace("*", "")
            .replace("`", "")
    }
}

@Composable
fun FormattedAiText(
    rawText: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val extended = LocalFirstAidColors.current
    val blocks = remember(rawText) { AiTextFormatter.parseBlocks(rawText) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is FormattedBlock.Heading -> {
                    if (index > 0) Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                is FormattedBlock.Bullet -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.emergencyCardBg
                        )
                        Text(
                            text = AiTextFormatter.toStyledInlineText(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is FormattedBlock.Numbered -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.emergencyCardBg
                        )
                        Text(
                            text = AiTextFormatter.toStyledInlineText(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is FormattedBlock.Paragraph -> {
                    Text(
                        text = AiTextFormatter.toStyledInlineText(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }
        }
    }
}
