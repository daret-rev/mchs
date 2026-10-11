package com.dar.daret_rev.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

private object HelpResources

private sealed interface HelpBlock {
    data class Heading(val text: String, val level: Int) : HelpBlock
    data class Paragraph(val text: String) : HelpBlock
    data class ListItem(val text: String, val number: String?) : HelpBlock
    data class Illustration(val alt: String, val resourcePath: String) : HelpBlock
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val markdown = remember {
        HelpResources::class.java.getResourceAsStream("/help/README.md")
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: error("Не найдено руководство пользователя: /help/README.md")
    }
    val blocks = remember(markdown) { parseHelpMarkdown(markdown) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row {
            Button(onClick = onBack) {
                Text("← Назад")
            }
            Spacer(Modifier.width(16.dp))
            Text("Помощь", style = MaterialTheme.typography.h5)
        }
        Divider()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is HelpBlock.Heading -> Text(
                        text = block.text,
                        style = when {
                            block.level <= 1 -> MaterialTheme.typography.h4
                            block.level == 2 -> MaterialTheme.typography.h5
                            else -> MaterialTheme.typography.h6
                        },
                        color = MaterialTheme.colors.primary
                    )
                    is HelpBlock.Paragraph -> Text(
                        text = block.text,
                        style = MaterialTheme.typography.body1
                    )
                    is HelpBlock.ListItem -> Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = block.number?.let { "$it. " } ?: "• ",
                            style = MaterialTheme.typography.body1,
                            color = MaterialTheme.colors.primary
                        )
                        Text(
                            text = block.text,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.body1
                        )
                    }
                    is HelpBlock.Illustration -> HelpIllustration(block)
                }
            }
        }
    }
}

@Composable
private fun HelpIllustration(illustration: HelpBlock.Illustration) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = 2.dp,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Image(
                painter = painterResource(illustration.resourcePath.removePrefix("/")),
                contentDescription = illustration.alt,
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                contentScale = ContentScale.Fit
            )
            if (illustration.alt.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(illustration.alt, style = MaterialTheme.typography.caption)
            }
        }
    }
}

private fun parseHelpMarkdown(markdown: String): List<HelpBlock> {
    val blocks = mutableListOf<HelpBlock>()
    val paragraphLines = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphLines.isNotEmpty()) {
            blocks += HelpBlock.Paragraph(paragraphLines.joinToString(" ").renderInlineMarkdown())
            paragraphLines.clear()
        }
    }

    markdown.lineSequence().forEach { sourceLine ->
        val line = sourceLine.trim()
        when {
            line.isEmpty() -> flushParagraph()
            line.startsWith("#") -> {
                flushParagraph()
                val level = line.takeWhile { it == '#' }.length
                blocks += HelpBlock.Heading(
                    text = line.drop(level).trim().renderInlineMarkdown(),
                    level = level
                )
            }
            line.startsWith("![") -> {
                flushParagraph()
                val match = Regex("""!\[(.*?)]\((.*?)\)""").find(line)
                if (match != null) {
                    val resourcePath = match.groupValues[2]
                        .removePrefix("./")
                        .let { "/help/$it" }
                    blocks += HelpBlock.Illustration(
                        alt = match.groupValues[1].renderInlineMarkdown(),
                        resourcePath = resourcePath
                    )
                } else {
                    paragraphLines += line
                }
            }
            Regex("""^(\d+)\.\s+(.*)$""").matches(line) -> {
                flushParagraph()
                val match = Regex("""^(\d+)\.\s+(.*)$""").matchEntire(line)!!
                blocks += HelpBlock.ListItem(
                    text = match.groupValues[2].renderInlineMarkdown(),
                    number = match.groupValues[1]
                )
            }
            line.startsWith("- ") || line.startsWith("* ") -> {
                flushParagraph()
                blocks += HelpBlock.ListItem(
                    text = line.drop(2).renderInlineMarkdown(),
                    number = null
                )
            }
            line.startsWith("**Скрин") -> {
                flushParagraph()
                blocks += HelpBlock.Paragraph(line.renderInlineMarkdown())
            }
            else -> paragraphLines += line
        }
    }
    flushParagraph()
    return blocks
}

private fun String.renderInlineMarkdown(): String = replace(Regex("""\[([^]]+)]\([^)]+\)"""), "$1")
    .replace("**", "")
    .replace("`", "")
