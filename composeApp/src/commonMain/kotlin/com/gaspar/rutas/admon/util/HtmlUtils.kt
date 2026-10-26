package com.gaspar.rutas.admon.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration

fun htmlToWhatsAppMarkdown(html: String?): String {
    if (html.isNullOrBlank()) return ""

    var text = html

    // Replace line breaks and paragraphs with newlines
    text = text.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
    text = text.replace(Regex("<p.*?>", RegexOption.IGNORE_CASE), "")

    // Lists
    text = text.replace(Regex("<li>", RegexOption.IGNORE_CASE), "- ")
    text = text.replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("</?ul.*?>", RegexOption.IGNORE_CASE), "\n")
    text = text.replace(Regex("</?ol.*?>", RegexOption.IGNORE_CASE), "\n")

    // Bold
    text = text.replace(Regex("</?b>", RegexOption.IGNORE_CASE), "*")
    text = text.replace(Regex("</?strong>", RegexOption.IGNORE_CASE), "*")

    // Italic
    text = text.replace(Regex("</?i>", RegexOption.IGNORE_CASE), "_")
    text = text.replace(Regex("</?em>", RegexOption.IGNORE_CASE), "_")

    // Strikethrough
    text = text.replace(Regex("</?s>", RegexOption.IGNORE_CASE), "~")
    text = text.replace(Regex("</?strike>", RegexOption.IGNORE_CASE), "~")
    text = text.replace(Regex("</?del>", RegexOption.IGNORE_CASE), "~")

    // Remove all remaining HTML tags
    text = text.replace(Regex("<[^>]+>"), "")

    // Unescape HTML entities
    text = text.replace("&nbsp;", " ")
    text = text.replace("&amp;", "&")
    text = text.replace("&lt;", "<")
    text = text.replace("&gt;", ">")
    text = text.replace("&quot;", "\"")
    text = text.replace("&#39;", "'")

    // Clean up multiple newlines
    text = text.replace(Regex("\\n{3,}"), "\n\n")

    return text.trim()
}

fun parseWhatsAppMarkdownToAnnotatedString(text: String): AnnotatedString {
    return buildAnnotatedString {
        var currentIndex = 0
        // Regex to match *bold*, _italic_, ~strikethrough~
        // It uses a positive lookbehind and lookahead to avoid matching mid-word like in URLs,
        // but for simplicity we match the marker, the content, and the marker.
        val pattern = Regex("([*_~])(.+?)\\1")
        val matches = pattern.findAll(text)
        
        for (match in matches) {
            val start = match.range.first
            val end = match.range.last + 1
            
            // Append text before the match
            if (currentIndex < start) {
                append(text.substring(currentIndex, start))
            }
            
            val marker = match.groupValues[1]
            val content = match.groupValues[2]
            
            val style = when (marker) {
                "*" -> SpanStyle(fontWeight = FontWeight.Bold)
                "_" -> SpanStyle(fontStyle = FontStyle.Italic)
                "~" -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                else -> SpanStyle()
            }
            
            pushStyle(style)
            append(content)
            pop()
            
            currentIndex = end
        }
        
        // Append remaining text
        if (currentIndex < text.length) {
            append(text.substring(currentIndex))
        }
    }
}
